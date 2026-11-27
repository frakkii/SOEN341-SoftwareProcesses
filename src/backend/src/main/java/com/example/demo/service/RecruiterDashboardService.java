package com.example.demo.service;

import com.example.demo.dto.RecruiterDashboardResponse;
import com.example.demo.dto.RecruiterDashboardResponse.Activity;
import com.example.demo.dto.RecruiterDashboardResponse.PostingSummary;
import com.example.demo.dto.RecruiterDashboardResponse.Summary;
import com.example.demo.model.Application;
import com.example.demo.model.ApplicationStatus;
import com.example.demo.model.JobPosting;
import com.example.demo.model.PersonUser;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.JobPostingRepository;
import com.example.demo.repository.PersonUserRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// The recruiter home page: a summary of the logged-in recruiter's postings, where
// their applicants are in the hiring pipeline, and what happened recently. The
// controller works out who is logged in; this class only receives their id.
@Service
public class RecruiterDashboardService {

    // "New" applicants and "closing soon" postings both look one week ahead/back
    static final int WINDOW_DAYS = 7;
    static final int ACTIVITY_LIMIT = 8;

    private final JobPostingRepository postings;
    private final ApplicationRepository applications;
    private final PersonUserRepository personUsers;

    public RecruiterDashboardService(JobPostingRepository postings, ApplicationRepository applications,
                                     PersonUserRepository personUsers) {
        this.postings = postings;
        this.applications = applications;
        this.personUsers = personUsers;
    }

    public RecruiterDashboardResponse dashboard(Integer employerId) {
        List<JobPosting> mine = postings.findByEmployerId(employerId);
        List<Application> received = mine.isEmpty()
                ? List.of()
                : applications.findByPostIdIn(mine.stream().map(JobPosting::getId).toList());
        Map<Integer, PersonUser> people = personUsers
                .findAllById(received.stream().map(Application::getPersonId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(PersonUser::getId, Function.identity()));
        return build(mine, received, people, LocalDate.now(), Instant.now());
    }

    // The whole dashboard from already-loaded data, so the counting rules can be unit
    // tested with fixed dates. applications must only be ones to these postings.
    static RecruiterDashboardResponse build(List<JobPosting> mine, List<Application> applications,
                                            Map<Integer, PersonUser> people, LocalDate today, Instant now) {
        Instant newSince = now.minus(Duration.ofDays(WINDOW_DAYS));
        Map<Integer, List<Application>> byPosting = applications.stream()
                .collect(Collectors.groupingBy(Application::getPostId));

        List<PostingSummary> postingSummaries = mine.stream()
                .sorted(Comparator.comparing(JobPosting::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(p -> {
                    List<Application> apps = byPosting.getOrDefault(p.getId(), List.of());
                    return new PostingSummary(p.getId(), p.getTitle(), p.getLocation(), statusOf(p),
                            p.getApplicationDeadline(), apps.size(), countNew(apps, newSince), countAwaiting(apps));
                })
                .toList();

        int open = 0;
        int closed = 0;
        int archived = 0;
        int closingSoon = 0;
        for (JobPosting p : mine) {
            String status = statusOf(p);
            if (JobPosting.ARCHIVED.equals(status)) {
                archived++;
            } else if (JobPosting.CLOSED.equals(status)) {
                closed++;
            } else {
                open++;
                LocalDate deadline = p.getApplicationDeadline();
                if (deadline != null && !deadline.isBefore(today) && !deadline.isAfter(today.plusDays(WINDOW_DAYS))) {
                    closingSoon++;
                }
            }
        }

        Map<String, Long> pipeline = new LinkedHashMap<>();
        for (ApplicationStatus stage : ApplicationStatus.values()) {
            pipeline.put(stage.getLabel(), 0L);
        }
        applications.forEach(a -> pipeline.merge(a.getStatus().getLabel(), 1L, Long::sum));

        Map<Integer, String> titles = mine.stream()
                .filter(p -> p.getId() != null)
                .collect(Collectors.toMap(JobPosting::getId, JobPosting::getTitle));
        List<Activity> activity = applications.stream()
                .sorted(Comparator.comparing(RecruiterDashboardService::lastChange).reversed()
                        .thenComparing(Application::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(ACTIVITY_LIMIT)
                .map(a -> new Activity(a.getId(), a.getPostId(), titles.get(a.getPostId()),
                        nameOf(people.get(a.getPersonId())),
                        a.getUpdatedAt().isAfter(a.getAppliedAt()) ? "STATUS_CHANGED" : "APPLIED",
                        a.getStatus().getLabel(), lastChange(a).toString()))
                .toList();

        Summary summary = new Summary(open, closed, archived, closingSoon, applications.size(),
                countNew(applications, newSince), countAwaiting(applications));
        return new RecruiterDashboardResponse(summary, pipeline, postingSummaries, activity);
    }

    // Rows from before the status column existed have no status and count as open
    private static String statusOf(JobPosting posting) {
        return posting.getStatus() == null ? JobPosting.OPEN : posting.getStatus();
    }

    private static long countNew(List<Application> apps, Instant since) {
        return apps.stream().filter(a -> !a.getAppliedAt().isBefore(since)).count();
    }

    private static long countAwaiting(List<Application> apps) {
        return apps.stream().filter(a -> a.getStatus() == ApplicationStatus.APPLIED).count();
    }

    private static Instant lastChange(Application a) {
        return a.getUpdatedAt() == null ? a.getAppliedAt() : a.getUpdatedAt();
    }

    private static String nameOf(PersonUser person) {
        if (person == null) {
            return "A candidate";
        }
        String full = ((person.getName() == null ? "" : person.getName()) + " "
                + (person.getSurname() == null ? "" : person.getSurname())).trim();
        return full.isEmpty() ? "A candidate" : full;
    }
}
