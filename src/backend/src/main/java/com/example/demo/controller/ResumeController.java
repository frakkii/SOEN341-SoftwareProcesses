package com.example.demo.controller;

import com.example.demo.dto.UploadedDocument;
import com.example.demo.exception.ApplicationException;
import com.example.demo.model.Resume;
import com.example.demo.repository.ResumeRepository;
import com.example.demo.repository.ResumeRepository.ResumeInfo;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

// The logged-in job seeker's resumes: the current one plus earlier versions. The job seeker
// comes from the session set up at login, never from the request, so users can only see and
// change their own.
@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private static final String JOB_SEEKER = "Job Seeker";

    private final ResumeRepository resumes;

    public ResumeController(ResumeRepository resumes) {
        this.resumes = resumes;
    }

    @GetMapping
    public ResponseEntity<?> getResume(HttpSession session) {
        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }

        Optional<ResumeInfo> info = resumes.findFirstInfoByPersonIdAndCurrentTrueOrderByUploadedAtDesc(personId);
        if (info.isEmpty()) {
            return noResume();
        }
        return ResponseEntity.ok(Map.of(
                "fileName", info.get().getFileName(),
                "fileSize", info.get().getFileSize(),
                "uploadedAt", info.get().getUploadedAt().toString()
        ));
    }

    @GetMapping("/file")
    public ResponseEntity<?> downloadResume(HttpSession session) {
        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }

        Optional<Resume> resume = resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(personId);
        if (resume.isEmpty()) {
            return noResume();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resume.get().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(resume.get().getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(resume.get().getData());
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> uploadResume(@RequestParam(value = "resume", required = false) MultipartFile file,
                                          HttpSession session) {

        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }

        UploadedDocument document;
        try {
            document = UploadedDocumentValidator.validate(file, "Resume");
        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getStatus()).body(Map.of("message", e.getMessage()));
        }

        Optional<Resume> currentResume = resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(personId);
        boolean replacing = currentResume.isPresent();

        // The new upload becomes the current resume; earlier ones are kept as older versions
        resumes.retireCurrent(personId);
        resumes.save(new Resume(personId, document.fileName(), document.contentType(), document.data()));

        return ResponseEntity.status(replacing ? 200 : 201).body(Map.of(
                "message", replacing ? "Resume replaced successfully." : "Resume uploaded successfully.",
                "action", replacing ? "replaced" : "created",
                "fileName", document.fileName(),
                "fileSize", document.data().length
        ));
    }

    // Every version the job seeker has uploaded, newest first
    @GetMapping("/versions")
    public ResponseEntity<?> getResumeVersions(HttpSession session) {
        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }
        return ResponseEntity.ok(resumes.findAllByPersonIdOrderByUploadedAtDesc(personId));
    }

    // Makes an earlier version the current resume again (the one sent with new applications)
    @PutMapping("/versions/{resumeId}/current")
    @Transactional
    public ResponseEntity<?> selectCurrentResume(@PathVariable Long resumeId, HttpSession session) {
        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }

        Optional<Resume> selected = resumes.findByIdAndPersonId(resumeId, personId);
        if (selected.isEmpty()) {
            return noResume();
        }

        resumes.retireCurrent(personId);
        selected.get().setCurrent(true);
        resumes.save(selected.get());
        return ResponseEntity.noContent().build();
    }

    // Deletes the current resume; the newest remaining version, if any, becomes current
    @DeleteMapping
    @Transactional
    public ResponseEntity<?> deleteResume(HttpSession session) {
        Integer personId = jobSeekerId(session);
        if (personId == null) {
            return notJobSeeker(session);
        }

        Optional<Resume> currentResume = resumes.findFirstByPersonIdAndCurrentTrueOrderByUploadedAtDesc(personId);
        if (currentResume.isEmpty()) {
            return noResume();
        }

        resumes.delete(currentResume.get());
        resumes.findFirstByPersonIdOrderByUploadedAtDesc(personId)
                .ifPresent(resume -> resume.setCurrent(true));
        return ResponseEntity.noContent().build();
    }


    // The logged-in job seeker's id, or null if nobody is logged in or it's a recruiter
    private static Integer jobSeekerId(HttpSession session) {
        if (!JOB_SEEKER.equals(session.getAttribute(AuthController.SESSION_ROLE))) {
            return null;
        }
        return (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
    }

    private static ResponseEntity<?> notJobSeeker(HttpSession session) {
        if (session.getAttribute(AuthController.SESSION_USER_ID) == null) {
            return ResponseEntity.status(401).body(Map.of("message", "Please sign in to manage your resume."));
        }
        return ResponseEntity.status(403).body(Map.of("message", "Only job seekers can upload a resume."));
    }

    private static ResponseEntity<?> noResume() {
        return ResponseEntity.status(404).body(Map.of("message", "No resume uploaded yet."));
    }

}