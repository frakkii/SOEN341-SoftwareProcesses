package com.example.demo.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

// Everything the recruiter home page shows, in one response (GET /api/recruiter/dashboard).
// Only the logged-in recruiter's postings and the applications to them are counted.
public record RecruiterDashboardResponse(
        Summary summary,
        Map<String, Long> pipeline,         // applicants per stage, in stage order, zero-filled
        List<PostingSummary> postings,      // every posting, archived ones included (the page splits them)
        List<Activity> recentActivity       // latest applications and status changes, newest first
) {

    // The numbers in the tiles at the top of the page
    public record Summary(
            int openPostings,
            int closedPostings,
            int archivedPostings,
            int closingSoon,                // open postings whose deadline is in the next 7 days
            long totalApplicants,
            long newApplicants,             // applied in the last 7 days
            long awaitingReview             // still at Applied: nobody has looked at them yet
    ) {
    }

    public record PostingSummary(
            Integer id,
            String title,
            String location,
            String status,
            LocalDate applicationDeadline,
            long applicants,
            long newApplicants,
            long awaitingReview
    ) {
    }

    // One line of the activity feed. kind is APPLIED for a new application, or
    // STATUS_CHANGED once the recruiter has moved it (status is then the new stage).
    // Only the applicant's name is included, not their contact details.
    public record Activity(
            Long applicationId,
            Integer postId,
            String postingTitle,
            String applicantName,
            String kind,
            String status,
            String at
    ) {
    }
}
