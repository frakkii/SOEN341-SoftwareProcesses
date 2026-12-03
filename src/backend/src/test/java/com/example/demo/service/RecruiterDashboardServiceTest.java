package com.example.demo.service;

import com.example.demo.dto.RecruiterDashboardResponse;
import com.example.demo.dto.RecruiterDashboardResponse.Activity;
import com.example.demo.dto.RecruiterDashboardResponse.PostingSummary;
import com.example.demo.model.Application;
import com.example.demo.model.ApplicationStatus;
import com.example.demo.model.JobPosting;
import com.example.demo.model.PersonUser;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// The dashboard's counting rules with fixed dates, without Spring or a database
class RecruiterDashboardServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);
    private static final Instant NOW = Instant.parse("2026-11-26T15:00:00Z");

    private static JobPosting posting(int id, String title, String status, LocalDate deadline) {
        JobPosting p = new JobPosting(1, title, "Eng", "$1", "Java", "Desc", deadline, "Montreal", null, null);
        ReflectionTestUtils.setField(p, "id", id);
        ReflectionTestUtils.setField(p, "status", status);
        return p;
    }

    private static Application application(long id, int personId, int postId, ApplicationStatus status,
                                           Instant appliedAt, Instant updatedAt) {
        Application a = new Application(personId, postId);
        ReflectionTestUtils.setField(a, "id", id);
        ReflectionTestUtils.setField(a, "status", status.name());
        ReflectionTestUtils.setField(a, "appliedAt", appliedAt);
        ReflectionTestUtils.setField(a, "updatedAt", updatedAt);
        return a;
    }

    private static Instant daysAgo(int days) {
        return NOW.minus(Duration.ofDays(days));
    }

    private static PersonUser person(int id, String name, String surname) {
        PersonUser p = new PersonUser(name.toLowerCase() + "@mail.test", name, surname, "Canada", "QC",
                "Montreal", "1 Main St", "H1H 1H1", "514", "secret");
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    @Test
    void noPostingsGivesAnEmptyDashboardWithEveryStageAtZero() {
        RecruiterDashboardResponse d = RecruiterDashboardService.build(List.of(), List.of(), Map.of(), TODAY, NOW);

        assertThat(d.summary().openPostings()).isZero();
        assertThat(d.summary().totalApplicants()).isZero();
        assertThat(d.postings()).isEmpty();
        assertThat(d.recentActivity()).isEmpty();
        assertThat(d.pipeline()).containsExactly(
                Map.entry("Applied", 0L), Map.entry("Under Review", 0L), Map.entry("Interview", 0L),
                Map.entry("Offered", 0L), Map.entry("Rejected", 0L));
    }

    @Test
    void postingsAreCountedByStatusAndOnlyOpenOnesCanBeClosingSoon() {
        List<JobPosting> mine = List.of(
                posting(1, "Due today", "Open", TODAY),
                posting(2, "Due in 7 days", "Open", TODAY.plusDays(7)),
                posting(3, "Due in 8 days", "Open", TODAY.plusDays(8)),
                posting(4, "Old row without status", null, TODAY.plusDays(3)),
                posting(5, "Closed soon", "Closed", TODAY.plusDays(2)),
                posting(6, "Archived", "Archived", TODAY.plusDays(2)),
                posting(7, "Deadline passed", "Open", TODAY.minusDays(1)));

        RecruiterDashboardResponse.Summary s =
                RecruiterDashboardService.build(mine, List.of(), Map.of(), TODAY, NOW).summary();

        assertThat(s.openPostings()).isEqualTo(5);
        assertThat(s.closedPostings()).isEqualTo(1);
        assertThat(s.archivedPostings()).isEqualTo(1);
        assertThat(s.closingSoon()).isEqualTo(3);   // 1, 2 and 4
    }

    @Test
    void applicantsAreCountedPerPostingPerStageAndAsNewWithinSevenDays() {
        List<JobPosting> mine = List.of(posting(1, "Dev", "Open", TODAY.plusDays(30)),
                posting(2, "QA", "Closed", TODAY.plusDays(30)));
        List<Application> apps = List.of(
                application(10, 100, 1, ApplicationStatus.APPLIED, daysAgo(1), daysAgo(1)),
                application(11, 101, 1, ApplicationStatus.INTERVIEW, daysAgo(7), daysAgo(2)),
                application(12, 102, 1, ApplicationStatus.REJECTED, daysAgo(8), daysAgo(3)),
                application(13, 103, 2, ApplicationStatus.APPLIED, daysAgo(20), daysAgo(20)));

        RecruiterDashboardResponse d = RecruiterDashboardService.build(mine, apps, Map.of(), TODAY, NOW);

        assertThat(d.summary().totalApplicants()).isEqualTo(4);
        assertThat(d.summary().newApplicants()).isEqualTo(2);      // exactly 7 days ago still counts
        assertThat(d.summary().awaitingReview()).isEqualTo(2);
        assertThat(d.pipeline()).containsEntry("Applied", 2L).containsEntry("Interview", 1L)
                .containsEntry("Rejected", 1L).containsEntry("Under Review", 0L);

        PostingSummary dev = d.postings().stream().filter(p -> p.id() == 1).findFirst().orElseThrow();
        assertThat(dev.applicants()).isEqualTo(3);
        assertThat(dev.newApplicants()).isEqualTo(2);
        assertThat(dev.awaitingReview()).isEqualTo(1);
        PostingSummary qa = d.postings().stream().filter(p -> p.id() == 2).findFirst().orElseThrow();
        assertThat(qa.applicants()).isEqualTo(1);
        assertThat(qa.newApplicants()).isZero();
        assertThat(qa.status()).isEqualTo("Closed");
    }

    @Test
    void postingsAreListedNewestFirst() {
        List<JobPosting> mine = List.of(posting(3, "B", "Open", TODAY), posting(9, "C", "Open", TODAY),
                posting(1, "A", "Archived", TODAY));

        assertThat(RecruiterDashboardService.build(mine, List.of(), Map.of(), TODAY, NOW).postings())
                .extracting(PostingSummary::id).containsExactly(9, 3, 1);
    }

    @Test
    void activityShowsTheLatestChangesWithNamesAndKind() {
        List<JobPosting> mine = List.of(posting(1, "Dev", "Open", TODAY.plusDays(30)));
        List<Application> apps = List.of(
                application(10, 100, 1, ApplicationStatus.APPLIED, daysAgo(1), daysAgo(1)),
                application(11, 101, 1, ApplicationStatus.INTERVIEW, daysAgo(9), NOW.minus(Duration.ofHours(2))),
                application(12, 999, 1, ApplicationStatus.APPLIED, daysAgo(3), daysAgo(3)));
        Map<Integer, PersonUser> people = Map.of(100, person(100, "Ana", "Lee"), 101, person(101, "Ben", "Roy"));

        List<Activity> feed = RecruiterDashboardService.build(mine, apps, people, TODAY, NOW).recentActivity();

        assertThat(feed).extracting(Activity::applicationId).containsExactly(11L, 10L, 12L);
        assertThat(feed.get(0).kind()).isEqualTo("STATUS_CHANGED");
        assertThat(feed.get(0).status()).isEqualTo("Interview");
        assertThat(feed.get(0).applicantName()).isEqualTo("Ben Roy");
        assertThat(feed.get(0).postingTitle()).isEqualTo("Dev");
        assertThat(feed.get(1).kind()).isEqualTo("APPLIED");
        assertThat(feed.get(2).applicantName()).isEqualTo("A candidate");   // account no longer found
    }

    @Test
    void activityIsLimitedToTheLatestEight() {
        List<JobPosting> mine = List.of(posting(1, "Dev", "Open", TODAY.plusDays(30)));
        List<Application> apps = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            apps.add(application(i, 100 + i, 1, ApplicationStatus.APPLIED, daysAgo(i), daysAgo(i)));
        }

        List<Activity> feed = RecruiterDashboardService.build(mine, apps, Map.of(), TODAY, NOW).recentActivity();

        assertThat(feed).hasSize(RecruiterDashboardService.ACTIVITY_LIMIT);
        assertThat(feed.get(0).applicationId()).isZero();
    }
}
