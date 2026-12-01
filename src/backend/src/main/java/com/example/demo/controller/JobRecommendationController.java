package com.example.demo.controller;

import com.example.demo.exception.ApplicationException;
import com.example.demo.service.JobRecommendationService;
import com.example.demo.service.JobRecommendationService.RecommendationsView;
import com.example.demo.service.JobRecommendationService.StoredRecommendations;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// AI job matching: open postings recommended to the logged-in job seeker from their current
// resume and profile, each with a short reason. The last result is kept in the session and
// reused while nothing it was made from changes (see JobRecommendationService.REUSE_FOR), so
// opening the jobs page again doesn't call the AI again.
@RestController
public class JobRecommendationController {

    static final String SESSION_KEY = "jobRecommendations";
    private static final String JOB_SEEKER = "Job Seeker";

    private final JobRecommendationService recommendations;

    public JobRecommendationController(JobRecommendationService recommendations) {
        this.recommendations = recommendations;
    }

    @GetMapping("/api/jobs/recommendations")
    public ResponseEntity<RecommendationsView> recommend(HttpSession session) {
        Integer personId = jobSeekerId(session);
        StoredRecommendations previous = session.getAttribute(SESSION_KEY) instanceof StoredRecommendations s ? s : null;
        StoredRecommendations latest = recommendations.recommend(personId, previous);
        session.setAttribute(SESSION_KEY, latest);
        return ResponseEntity.ok(latest.view());
    }

    // 401 if nobody is logged in, 403 if it's a recruiter
    private static Integer jobSeekerId(HttpSession session) {
        Integer userId = (Integer) session.getAttribute(AuthController.SESSION_USER_ID);
        if (userId == null) {
            throw new ApplicationException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        if (!JOB_SEEKER.equals(session.getAttribute(AuthController.SESSION_ROLE))) {
            throw new ApplicationException(HttpStatus.FORBIDDEN, "Only job seekers can get job recommendations.");
        }
        return userId;
    }
}
