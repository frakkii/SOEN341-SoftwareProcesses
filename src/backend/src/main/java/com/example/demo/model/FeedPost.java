package com.example.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

// A post on the home feed, written by a job seeker or a recruiter
@Entity
@Table(name = "feed_post")
public class FeedPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "author_role", nullable = false, length = 20)
    private String authorRole;

    @Column(name = "author_id", nullable = false)
    private Integer authorId;

    @Column(nullable = false, length = 2000)
    private String body;

    // The photo as a data URL, or null
    @Column(name = "image_data", columnDefinition = "TEXT")
    private String imageData;

    @Column(name = "job_lead", nullable = false)
    private boolean jobLead;

    @Column(name = "event_title", length = 120)
    private String eventTitle;

    @Column(name = "event_when", length = 120)
    private String eventWhen;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FeedPost() {
        // Only for JPA, which creates entities through a no-argument constructor
    }

    public FeedPost(String authorRole, Integer authorId, String body, String imageData, boolean jobLead) {
        this.authorRole = authorRole;
        this.authorId = authorId;
        this.body = body;
        this.imageData = imageData;
        this.jobLead = jobLead;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getAuthorRole() {
        return authorRole;
    }

    public Integer getAuthorId() {
        return authorId;
    }

    public String getBody() {
        return body;
    }

    public String getImageData() {
        return imageData;
    }

    public boolean isJobLead() {
        return jobLead;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public String getEventWhen() {
        return eventWhen;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
