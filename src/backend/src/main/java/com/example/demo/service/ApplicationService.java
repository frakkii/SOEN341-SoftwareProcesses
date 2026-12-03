package com.example.demo.service;

import com.example.demo.dto.ApplicationResponse;
import com.example.demo.dto.UploadedDocument;
import com.example.demo.exception.ApplicationException;
import com.example.demo.model.Application;
import com.example.demo.model.ApplicationStatus;
import com.example.demo.model.ApplicationStatusHistory;
import com.example.demo.model.EmployerUser;
import com.example.demo.model.JobPosting;
import com.example.demo.repository.ApplicationRepository;
import com.example.demo.repository.ApplicationStatusHistoryRepository;
import com.example.demo.repository.EmployerUserRepository;
import com.example.demo.repository.JobPostingRepository;
import com.example.demo.repository.ResumeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// Submitting and tracking job applications. The controller works out who is
// logged in; this class only receives their id.
@Service
public class ApplicationService {

    private static final int MAX_COVER_LETTER_LENGTH = 10000;

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applications;
    private final ApplicationStatusHistoryRepository statusHistory;
    private final ResumeRepository resumes;
    private final JobPostingRepository postings;
    private final EmployerUserRepository employers;
    private final NotificationService notifications;

    public ApplicationService(ApplicationRepository applications, ApplicationStatusHistoryRepository statusHistory,
                              ResumeRepository resumes,
                              JobPostingRepository postings, EmployerUserRepository employers,
                              NotificationService notifications) {
        this.applications = applications;
        this.statusHistory = statusHistory;
        this.resumes = resumes;
        this.postings = postings;
        this.employers = employers;
        this.notifications = notifications;
    }

    @Transactional
    public ApplicationResponse submitApplication(Integer personId, Integer postId) {
        return submitApplication(personId, postId, (String) null);
    }

    public ApplicationResponse submitApplication(Integer personId, Integer postId, String coverLetter) {
        return submitApplication(personId, postId, coverLetter, null);
    }

    public ApplicationResponse submitApplicationWithCoverLetterFile(Integer personId, Integer postId,
                                                                     UploadedDocument coverLetter) {
        return submitApplication(personId, postId, null, coverLetter);
    }

    private ApplicationResponse submitApplication(Integer personId, Integer postId, String coverLetter,
                                                  UploadedDocument coverLetterFile) {
        if (postId == null) {
            throw new ApplicationException("Job posting id is required.");
        }
        String normalizedCoverLetter = normalizeCoverLetter(coverLetter);
        if (applications.countPostings(postId) == 0) {
            throw new ApplicationException(HttpStatus.NOT_FOUND, "Job posting not found.");
        }
        if (applications.existsByPersonIdAndPostId(personId, postId)) {
            throw alreadyApplied();
        }
        if (applications.countOpenPostings(postId) == 0) {
            throw new ApplicationException("This job posting is no longer accepting applications.");
        }
        if (!resumes.existsByPersonIdAndCurrentTrue(personId)) {
            throw new ApplicationException("Please upload your resume before applying.");
        }

        // The unique constraint on (person_id, post_id) also covers two requests at once
        Application saved;
        try {
            saved = applications.saveAndFlush(new Application(
                    personId,
                    postId,
                    normalizedCoverLetter,
                    coverLetterFile == null ? null : coverLetterFile.fileName(),
                    coverLetterFile == null ? null : coverLetterFile.contentType(),
                    coverLetterFile == null ? null : coverLetterFile.data()));
        } catch (DataIntegrityViolationException e) {
            if (applications.existsByPersonIdAndPostId(personId, postId)) {
                throw alreadyApplied(e);
            }
            // Any other database error is not a duplicate: say so instead of "already applied"
            log.error("Could not save an application because of a database error.", e);
            throw new ApplicationException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Your application couldn't be saved. Please try again.", e);
        }
        statusHistory.save(new ApplicationStatusHistory(saved.getId(), ApplicationStatus.APPLIED, saved.getAppliedAt()));
        JobPosting posting = postings.findById(postId).orElseThrow();
        notifications.create(
                "Recruiter",
                posting.getEmployerId(),
                "New job application",
                "A candidate applied to " + posting.getTitle() + ".",
                NotificationService.NEW_APPLICATION,
                "/recruiterpostings.html",
                "NEW_APPLICATION:" + saved.getId());
        return describe(List.of(saved)).get(0);
    }

    private static String normalizeCoverLetter(String coverLetter) {
        if (coverLetter == null || coverLetter.isBlank()) {
            return null;
        }
        String normalized = coverLetter.trim();
        if (normalized.length() > MAX_COVER_LETTER_LENGTH) {
            throw new ApplicationException("Cover letter must be at most "
                    + MAX_COVER_LETTER_LENGTH + " characters.");
        }
        return normalized;
    }

    public List<ApplicationResponse> getApplications(Integer personId) {
        return describe(applications.findByPersonIdOrderByAppliedAtDesc(personId));
    }

    public ApplicationResponse getApplication(Integer personId, Long applicationId) {
        // Another job seeker's application looks the same as a missing one
        Application application = applications.findByIdAndPersonId(applicationId, personId)
                .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "Application not found."));
        return describe(List.of(application)).get(0);
    }

    public Application getApplicationCoverLetter(Integer personId, Long applicationId) {
        Application application = applications.findByIdAndPersonId(applicationId, personId)
                .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "Application not found."));
        if (!application.hasCoverLetterFile()) {
            throw new ApplicationException(HttpStatus.NOT_FOUND, "This application has no cover letter file.");
        }
        return application;
    }

    // Adds each application's job title and company, loading the postings and employers in two queries
    private List<ApplicationResponse> describe(List<Application> list) {
        List<Long> applicationIds = list.stream().map(Application::getId).toList();
        Map<Long, List<ApplicationStatusHistory>> histories = new HashMap<>();
        if (!applicationIds.isEmpty()) {
            statusHistory.findByApplicationIdInOrderByEnteredAtAscIdAsc(applicationIds)
                    .forEach(entry -> histories.computeIfAbsent(entry.getApplicationId(), id -> new ArrayList<>())
                            .add(entry));
        }
        Map<Integer, JobPosting> postingsById = postings.findAllById(
                        list.stream().map(Application::getPostId).distinct().toList()).stream()
                .collect(Collectors.toMap(JobPosting::getId, Function.identity()));
        Map<Integer, String> companies = employers.findAllById(
                        postingsById.values().stream().map(JobPosting::getEmployerId).distinct().toList()).stream()
                .collect(Collectors.toMap(EmployerUser::getId, EmployerUser::getCompanyName));

        return list.stream().map(a -> {
            JobPosting posting = postingsById.get(a.getPostId());
            List<ApplicationStatusHistory> history = histories.getOrDefault(a.getId(), List.of());
            boolean historyAvailable = hasCompleteHistory(a, history);
            return ApplicationResponse.from(a,
                    posting == null ? null : posting.getTitle(),
                    posting == null ? null : companies.get(posting.getEmployerId()),
                    historyAvailable,
                    historyAvailable ? stageDurations(history) : List.of());
        }).toList();
    }

    private static boolean hasCompleteHistory(Application application, List<ApplicationStatusHistory> history) {
        if (history.isEmpty()
                || history.get(0).getStatus() != ApplicationStatus.APPLIED
                || history.get(history.size() - 1).getStatus() != application.getStatus()
                || history.get(history.size() - 1).getExitedAt() != null) {
            return false;
        }
        for (int i = 0; i < history.size() - 1; i++) {
            if (history.get(i).getExitedAt() == null
                    || history.get(i).getExitedAt().isAfter(history.get(i + 1).getEnteredAt())) {
                return false;
            }
        }
        return true;
    }

    private static List<ApplicationResponse.StageDuration> stageDurations(List<ApplicationStatusHistory> history) {
        Instant now = Instant.now();
        return history.stream().map(entry -> {
            boolean active = entry.getExitedAt() == null;
            Instant end = active ? now : entry.getExitedAt();
            long elapsedSeconds = Math.max(0, Duration.between(entry.getEnteredAt(), end).getSeconds());
            return new ApplicationResponse.StageDuration(
                    entry.getStatus().getLabel(), entry.getEnteredAt(), entry.getExitedAt(), elapsedSeconds, active);
        }).toList();
    }

    private static ApplicationException alreadyApplied() {
        return new ApplicationException(HttpStatus.CONFLICT, "You have already applied to this job.");
    }

    private static ApplicationException alreadyApplied(Throwable cause) {
        return new ApplicationException(HttpStatus.CONFLICT, "You have already applied to this job.", cause);
    }
}
