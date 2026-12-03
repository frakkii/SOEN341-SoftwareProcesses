package com.example.demo.controller;

import com.example.demo.dto.ApplicantResponse;
import com.example.demo.dto.PostingUpdateRequest;
import com.example.demo.dto.RecruiterDashboardResponse;
import com.example.demo.exception.ApplicationException;
import com.example.demo.model.Application;
import com.example.demo.model.JobPosting;
import com.example.demo.model.Resume;
import com.example.demo.service.RecruiterDashboardService;
import com.example.demo.service.RecruiterService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

// A recruiter reviewing applicants. Like ApplicationController, the recruiter comes
// from the session set up at login, never from the request, so they only see the
// applications to their own postings.
@RestController
@RequestMapping("/api/recruiter")
public class RecruiterController {

    private static final String RECRUITER = "Recruiter";

    private final RecruiterService recruiterService;
    private final RecruiterDashboardService dashboardService;

    public RecruiterController(RecruiterService recruiterService, RecruiterDashboardService dashboardService) {
        this.recruiterService = recruiterService;
        this.dashboardService = dashboardService;
    }

    // Body of PATCH requests that change a status
    public record StatusRequest(String status) {
    }

    // Recruiter home: posting counts, applicant pipeline and recent activity
    @GetMapping("/dashboard")
    public ResponseEntity<RecruiterDashboardResponse> getDashboard(HttpSession session) {
        return ResponseEntity.ok(dashboardService.dashboard(recruiterId(session)));
    }

    @GetMapping("/postings/{postId}/applications")
    public ResponseEntity<List<ApplicantResponse>> getApplicants(@PathVariable Integer postId, HttpSession session) {
        return ResponseEntity.ok(recruiterService.getApplicants(recruiterId(session), postId));
    }

    @PatchMapping("/postings/{postId}")
    public ResponseEntity<?> setPostingStatus(@PathVariable Integer postId,
                                              @RequestBody(required = false) StatusRequest request,
                                              HttpSession session) {
        JobPosting posting = recruiterService.setPostingStatus(
                recruiterId(session), postId, request == null ? null : request.status());
        return ResponseEntity.ok(Map.of(
                "message", "Posting is now " + posting.getStatus() + ".",
                "postId", posting.getId(),
                "status", posting.getStatus()
        ));
    }

    // Edits a posting's details (title, deadline, location...); only its owner can
    @PutMapping("/postings/{postId}")
    public ResponseEntity<?> editPosting(@PathVariable Integer postId,
                                         @RequestBody(required = false) PostingUpdateRequest request,
                                         HttpSession session) {
        JobPosting posting = recruiterService.editPosting(recruiterId(session), postId, request);
        return ResponseEntity.ok(Map.of(
                "message", "Posting updated.",
                "postId", posting.getId(),
                "title", posting.getTitle(),
                "applicationDeadline", posting.getApplicationDeadline().toString(),
                "status", posting.getStatus()
        ));
    }

    @PatchMapping("/applications/{applicationId}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long applicationId,
                                          @RequestBody(required = false) StatusRequest request,
                                          HttpSession session) {
        ApplicantResponse applicant = recruiterService.updateStatus(
                recruiterId(session), applicationId, request == null ? null : request.status());
        return ResponseEntity.ok(Map.of(
                "message", "Status updated to " + applicant.status() + ".",
                "applicant", applicant
        ));
    }

    @GetMapping("/applications/{applicationId}/resume")
    public ResponseEntity<byte[]> downloadResume(@PathVariable Long applicationId, HttpSession session) {
        Resume resume = recruiterService.getApplicantResume(recruiterId(session), applicationId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resume.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(resume.getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(resume.getData());
    }

    @GetMapping("/applications/{applicationId}/cover-letter")
    public ResponseEntity<byte[]> downloadCoverLetter(@PathVariable Long applicationId, HttpSession session) {
        Application application = recruiterService.getApplicantCoverLetter(recruiterId(session), applicationId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(application.getCoverLetterContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(application.getCoverLetterFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(application.getCoverLetterData());
    }

    // The logged-in recruiter's id; 401 if nobody is logged in, 403 if it's a job seeker
    private static Integer recruiterId(HttpSession session) {
        Integer userId = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        if (userId == null) {
            throw new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        if (!RECRUITER.equals(session.getAttribute(AuthController.SESSION_ROLE))) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "Only recruiters can manage applicants.");
        }
        return userId;
    }
}
