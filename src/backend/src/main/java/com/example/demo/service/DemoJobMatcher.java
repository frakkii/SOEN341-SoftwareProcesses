package com.example.demo.service;

import com.example.demo.dto.JobMatches;
import com.example.demo.dto.JobMatches.Match;
import com.example.demo.service.JobKeywords.Overlap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Used when no Claude API key is configured, so job matching can be shown and tested without
// calling the API. It ranks postings by the keywords they share with the resume and profile, and
// each reason names only those shared keywords. The page labels these results as demo results.
public class DemoJobMatcher implements JobMatcher {

    static final String PREFIX = "Demo match (keyword overlap, not AI): ";

    @Override
    public boolean isDemo() {
        return true;
    }

    @Override
    public JobMatches match(MatchRequest request) {
        String seekerText = request.resumeText() + "\n" + request.profile().text();
        record Scored(Candidate posting, Overlap overlap, int order) {
        }
        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < request.candidates().size(); i++) {
            Candidate posting = request.candidates().get(i);
            Overlap overlap = JobKeywords.overlap(seekerText, posting);
            if (!overlap.isEmpty()) {
                scored.add(new Scored(posting, overlap, i));
            }
        }
        // Most shared keywords first; ties keep the candidates' order (newest posting first)
        scored.sort(Comparator.comparingInt((Scored s) -> -s.overlap().score()).thenComparingInt(Scored::order));

        List<Match> matches = new ArrayList<>();
        for (Scored s : scored.subList(0, Math.min(scored.size(), JobRecommendationService.MAX_RECOMMENDATIONS))) {
            List<String> keywords = new ArrayList<>(s.overlap().skills());
            keywords.addAll(s.overlap().titleWords());
            matches.add(new Match(s.posting().postId(), reason(s.overlap()), keywords));
        }
        return new JobMatches(matches);
    }

    static String reason(Overlap overlap) {
        StringBuilder reason = new StringBuilder(PREFIX);
        if (!overlap.skills().isEmpty()) {
            reason.append("your resume or profile mentions ").append(list(overlap.skills()))
                    .append(overlap.skills().size() == 1 ? ", which this posting lists as a required skill."
                            : ", which this posting lists as required skills.");
        }
        if (!overlap.titleWords().isEmpty()) {
            reason.append(overlap.skills().isEmpty() ? "your resume or profile mentions " : " It also mentions ")
                    .append(list(overlap.titleWords())).append(", from the job title.");
        }
        return reason.toString();
    }

    // "A", "A and B", "A, B and C"
    private static String list(List<String> words) {
        List<String> quoted = words.stream().map(w -> "“" + w + "”").toList();
        if (quoted.size() == 1) {
            return quoted.get(0);
        }
        return String.join(", ", quoted.subList(0, quoted.size() - 1)) + " and " + quoted.get(quoted.size() - 1);
    }
}
