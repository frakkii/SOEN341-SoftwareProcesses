package com.example.demo.service;

import com.example.demo.dto.JobMatches;
import com.example.demo.dto.JobMatches.Match;
import com.example.demo.model.Application;
import com.example.demo.model.JobPosting;
import com.example.demo.model.Resume;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.JobPostingRepository;
import com.example.demo.repository.PersonUserRepository;
import com.example.demo.repository.ResumeRepository;
import com.example.demo.service.JobMatcher.Candidate;
import com.example.demo.service.JobMatcher.MatchRequest;
import com.example.demo.service.JobMatcher.SeekerProfile;
import com.example.demo.service.ResumeAdvisor.ResumeContent;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// AI job matching: recommends open postings to a job seeker from their current resume and
// profile, each with a short reason. Candidates are open postings whose deadline hasn't passed
// and that the job seeker hasn't applied to. Whatever the matcher returns is checked here, so
// the page only ever shows real candidates with a reason.
@Service
public class JobRecommendationService {

    public static final String NOTICE = "These recommendations are AI-generated from your resume and profile. "
            + "Check each posting yourself before you apply; the AI can be wrong or miss context.";

    // How many postings are sent to the AI at most. With more open postings, the ones sharing
    // the most keywords with the resume and profile are sent.
    static final int MAX_CANDIDATES = 25;
    static final int MAX_RECOMMENDATIONS = 5;
    static final int MAX_REASON_CHARS = 400;
    static final int MAX_SKILLS = 6;
    static final int MAX_SKILL_CHARS = 40;
    // The same resume, profile and postings within this time reuse the last result instead of
    // calling the (paid) AI again each time the jobs page is opened
    static final Duration REUSE_FOR = Duration.ofMinutes(15);

    public enum State { OK, NO_RESUME, NO_OPEN_POSTINGS, NO_MATCHES }

    public record Recommendation(Integer postId, String title, String companyName, String location, String category,
                                 String jobType, String salary, LocalDate applicationDeadline, String reason,
                                 List<String> matchedSkills) implements Serializable {
    }

    public record RecommendationsView(State state, boolean demo, String notice, String message,
                                      List<Recommendation> recommendations) implements Serializable {
    }

    // The latest result, kept in the job seeker's session with what it was made from
    public record StoredRecommendations(Integer personId, Long resumeId, List<Integer> candidateIds,
                                        SeekerProfile profile, Instant createdAt,
                                        RecommendationsView view) implements Serializable {
    }

    private final ResumeRepository resumes;
    private final JobPostingRepository postings;
    private final ApplicationRepository applications;
    private final PersonUserRepository people;
    private final JobMatcher matcher;

    public JobRecommendationService(ResumeRepository resumes, JobPostingRepository postings,
                                    ApplicationRepository applications, PersonUserRepository people,
                                    JobMatcher matcher) {
        this.resumes = resumes;
        this.postings = postings;
        this.applications = applications;
        this.people = people;
        this.matcher = matcher;
    }

    // previous: the last result from this session, or null. It's reused if nothing it was made
    // from has changed and it's recent; otherwise the matcher runs again.
    public StoredRecommendations recommend(Integer personId, StoredRecommendations previous) {
        Optional<Resume> resume = resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(personId);
        if (resume.isEmpty()) {
            return stored(personId, null, List.of(), null, empty(State.NO_RESUME,
                    "Upload a resume to get job recommendations based on it."));
        }

        List<JobPosting> open = candidates(personId);
        List<Integer> candidateIds = open.stream().map(JobPosting::getId).toList();
        SeekerProfile profile = profile(personId);
        Long resumeId = resume.get().getId();
        if (open.isEmpty()) {
            return stored(personId, resumeId, candidateIds, profile, empty(State.NO_OPEN_POSTINGS,
                    "There are no open postings you haven't applied to yet. Check back soon."));
        }
        if (previous != null && personId.equals(previous.personId()) && resumeId.equals(previous.resumeId())
                && candidateIds.equals(previous.candidateIds()) && profile.equals(previous.profile())
                && previous.createdAt().plus(REUSE_FOR).isAfter(Instant.now())) {
            return previous;
        }

        ResumeContent content = ResumeContentReader.read(resume.get(), "AI job matcher");
        String resumeText = content.isPdf()
                ? PdfText.extract(content.pdf(), ResumeContentReader.MAX_TEXT_CHARS)
                : content.text();
        resumeText = resumeText == null ? "" : resumeText;

        List<Candidate> sent = mostRelevant(open.stream().map(JobRecommendationService::candidate).toList(),
                resumeText + "\n" + profile.text());
        JobMatches matches = matcher.match(new MatchRequest(content, resumeText, profile, sent));
        List<Recommendation> recommendations = clean(matches, open, sent);

        RecommendationsView view = recommendations.isEmpty()
                ? empty(State.NO_MATCHES, matcher.isDemo() && resumeText.isBlank()
                        ? "Demo mode couldn't read any text in your resume (it may be a scanned image), so it found no matches."
                        : "None of the open postings closely match your resume right now. "
                                + "Try the search below, or add your skills to your profile.")
                : new RecommendationsView(State.OK, matcher.isDemo(), NOTICE, "", recommendations);
        return stored(personId, resumeId, candidateIds, profile, view);
    }

    // Open postings whose deadline hasn't passed and that this job seeker hasn't applied to, newest first
    private List<JobPosting> candidates(Integer personId) {
        LocalDate today = LocalDate.now();
        Set<Integer> applied = applications.findByPersonIdOrderByAppliedAtDesc(personId).stream()
                .map(Application::getPostId)
                .collect(Collectors.toSet());
        return postings.findActivePostings("", "", "", "", today).stream()
                .filter(p -> p.isAcceptingApplications(today))
                .filter(p -> !applied.contains(p.getId()))
                .toList();
    }

    private SeekerProfile profile(Integer personId) {
        return people.findById(personId)
                .map(p -> new SeekerProfile(p.getHeadline(), p.getSkills(), p.getAbout()))
                .orElse(new SeekerProfile(null, null, null));
    }

    // The postings sent to the matcher: all of them, or the MAX_CANDIDATES sharing the most keywords
    static List<Candidate> mostRelevant(List<Candidate> all, String seekerText) {
        if (all.size() <= MAX_CANDIDATES) {
            return all;
        }
        record Ranked(Candidate candidate, int score, int order) {
        }
        List<Ranked> ranked = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            ranked.add(new Ranked(all.get(i), JobKeywords.overlap(seekerText, all.get(i)).score(), i));
        }
        return ranked.stream()
                .sorted(Comparator.comparingInt((Ranked r) -> -r.score()).thenComparingInt(Ranked::order))
                .limit(MAX_CANDIDATES)
                .map(Ranked::candidate)
                .toList();
    }

    // Keeps only matches the page can trust: a posting that was actually offered (each once),
    // a reason, and keywords that really appear in that posting
    static List<Recommendation> clean(JobMatches raw, List<JobPosting> open, List<Candidate> sent) {
        if (raw == null || raw.matches() == null) {
            return List.of();
        }
        Set<Integer> offered = sent.stream().map(Candidate::postId).collect(Collectors.toSet());
        Map<Integer, JobPosting> byId = open.stream().collect(Collectors.toMap(JobPosting::getId, Function.identity()));
        Set<Integer> used = new HashSet<>();
        List<Recommendation> out = new ArrayList<>();
        for (Match match : raw.matches()) {
            if (out.size() == MAX_RECOMMENDATIONS) {
                break;
            }
            if (match == null || match.postId() == null || !offered.contains(match.postId())
                    || !used.add(match.postId())) {
                continue;
            }
            String reason = trim(match.reason(), MAX_REASON_CHARS);
            if (reason.isEmpty()) {
                continue;
            }
            JobPosting p = byId.get(match.postId());
            out.add(new Recommendation(p.getId(), p.getTitle(), p.getCompanyName(), p.getLocation(),
                    category(p), p.getJobType(), p.getSalary(), p.getApplicationDeadline(), reason,
                    skillsInPosting(match.matchedSkills(), p)));
        }
        return List.copyOf(out);
    }

    private static List<String> skillsInPosting(List<String> skills, JobPosting p) {
        if (skills == null) {
            return List.of();
        }
        String postingText = String.join("\n", nz(p.getTitle()), nz(p.getRequiredSkills()), nz(p.getDescription()))
                .toLowerCase(Locale.ROOT);
        Set<String> seen = new LinkedHashSet<>();
        List<String> kept = new ArrayList<>();
        for (String skill : skills) {
            String s = skill == null ? "" : skill.strip();
            if (!s.isEmpty() && s.length() <= MAX_SKILL_CHARS && kept.size() < MAX_SKILLS
                    && seen.add(s.toLowerCase(Locale.ROOT)) && JobKeywords.contains(postingText, s)) {
                kept.add(s);
            }
        }
        return List.copyOf(kept);
    }

    private static Candidate candidate(JobPosting p) {
        return new Candidate(p.getId(), p.getTitle(), p.getCompanyName(), p.getLocation(), category(p),
                p.getJobType(), p.getRequiredSkills(), p.getDescription());
    }

    // Postings without an industry use their department, as in job search
    private static String category(JobPosting p) {
        return p.getIndustry() == null || p.getIndustry().isBlank() ? p.getDepartment() : p.getIndustry();
    }

    private RecommendationsView empty(State state, String message) {
        return new RecommendationsView(state, matcher.isDemo(), NOTICE, message, List.of());
    }

    private static StoredRecommendations stored(Integer personId, Long resumeId, List<Integer> candidateIds,
                                                SeekerProfile profile, RecommendationsView view) {
        return new StoredRecommendations(personId, resumeId, List.copyOf(candidateIds), profile, Instant.now(), view);
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        String stripped = value.strip();
        return stripped.length() > max ? stripped.substring(0, max - 1).strip() + "…" : stripped;
    }

    private static String nz(String value) {
        return value == null ? "" : value;
    }
}
