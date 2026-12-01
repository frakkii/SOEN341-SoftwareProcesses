package com.example.demo.service;

import com.example.demo.dto.JobMatches;
import com.example.demo.service.ResumeAdvisor.ResumeContent;

import java.io.Serializable;
import java.util.List;

// Picks the open postings that fit a job seeker. ClaudeJobMatcher asks the Claude API;
// DemoJobMatcher uses keyword overlap when no API key is configured (local runs, tests, CI).
// JobRecommendationService checks whatever comes back before the job seeker sees it.
public interface JobMatcher {

    JobMatches match(MatchRequest request);

    // True when the matches come from simple keyword rules rather than a real AI review
    boolean isDemo();

    // resume: as the AI reads it (a PDF, or a DOCX's text). resumeText: its plain text, for
    // keyword matching; empty when a PDF has no readable text (such as a scanned image).
    record MatchRequest(ResumeContent resume, String resumeText, SeekerProfile profile, List<Candidate> candidates) {
    }

    // Only what the job seeker wrote about their work. Name, email, phone and address are
    // never sent to the AI.
    record SeekerProfile(String headline, String skills, String about) implements Serializable {
        public String text() {
            return String.join("\n", nz(headline), nz(skills), nz(about)).strip();
        }

        private static String nz(String value) {
            return value == null ? "" : value;
        }
    }

    // One open posting the job seeker could be matched to
    record Candidate(Integer postId, String title, String company, String location, String category,
                     String jobType, String requiredSkills, String description) {
    }
}
