package com.example.demo.dto;

// Body of POST /api/applications: the job posting and optional cover letter
public record ApplicationRequest(Integer postId, String coverLetter) {
}
