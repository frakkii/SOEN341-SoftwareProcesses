package com.example.demo.dto;

import com.example.demo.model.Application;

import java.time.Instant;
import java.util.List;

// The API includes stage durations only when the complete status history is available.
// Times are ISO-8601; legacy applications without history are explicitly marked unavailable.
public record ApplicationResponse(
        Long id,
        Integer postId,
        String jobTitle,
        String companyName,
        String status,
        String appliedAt,
        String updatedAt,
        boolean historyAvailable,
        List<StageDuration> stageDurations,
        String coverLetterFileName
) {
    public static ApplicationResponse from(
            Application application,
            String jobTitle,
            String companyName,
            boolean historyAvailable,
            List<StageDuration> stageDurations) {
        return new ApplicationResponse(
                application.getId(),
                application.getPostId(),
                jobTitle,
                companyName,
                application.getStatus().getLabel(),
                application.getAppliedAt().toString(),
                application.getUpdatedAt().toString(),
                historyAvailable,
                stageDurations,
                application.getCoverLetterFileName()
        );
    }

    public record StageDuration(
            String stage,
            Instant enteredAt,
            Instant exitedAt,
            long elapsedSeconds,
            boolean active
    ) {
    }
}
