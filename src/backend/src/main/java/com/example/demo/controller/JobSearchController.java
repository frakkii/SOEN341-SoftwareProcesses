package com.example.demo.controller;

import com.example.demo.dto.JobListingResponse;
import com.example.demo.exception.ApplicationException;
import com.example.demo.service.JobPostingService;
import com.example.demo.service.SavedPostingService;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

// Job search for job seekers. Recruiters manage their own postings in JobPostingController.
@RestController
@RequestMapping("/api/jobs")
public class JobSearchController {

    private final JobPostingService jobPostingService;
    private final SavedPostingService savedPostings;

    public JobSearchController(JobPostingService jobPostingService, SavedPostingService savedPostings) {
        this.jobPostingService = jobPostingService;
        this.savedPostings = savedPostings;
    }

    @GetMapping
    public ResponseEntity<List<JobListingResponse>> getJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String industry,
            @RequestParam(required = false) String jobType) {
        return ResponseEntity.ok(jobPostingService.getActiveJobs(keyword, location, industry, jobType));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobListingResponse> getJobById(
            @PathVariable Integer id) {
        JobListingResponse job = jobPostingService.getJobById(id);
        return job == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(job);
    }

    @GetMapping("/saved")
    public List<Integer> getSavedPostings(HttpSession session) {
        return savedPostings.findSavedPostIds(jobSeekerId(session));
    }

    @PutMapping("/{id}/saved")
    public Map<String, Boolean> savePosting(@PathVariable Integer id, HttpSession session) {
        savedPostings.save(jobSeekerId(session), id);
        return Map.of("saved", true);
    }

    @DeleteMapping("/{id}/saved")
    public Map<String, Boolean> removeSavedPosting(@PathVariable Integer id, HttpSession session) {
        savedPostings.remove(jobSeekerId(session), id);
        return Map.of("saved", false);
    }

    private static Integer jobSeekerId(HttpSession session) {
        Integer userId = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        if (userId == null) {
            throw new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        if (!"Job Seeker".equals(session.getAttribute(AuthController.SESSION_ROLE))) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "Only job seekers can save postings.");
        }
        return userId;
    }
}
