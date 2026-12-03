package com.example.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

// A job seeker's application to one job posting. A job seeker can apply to a
// posting only once (unique person_id + post_id in the database).
@Entity
@Table(name = "application")
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "person_id")
    private Integer personId;

    @Column(name = "post_id")
    private Integer postId;

    @Column(name = "cover_letter", length = 10000)
    private String coverLetter;

    @Column(name = "cover_letter_file_name")
    private String coverLetterFileName;

    @Column(name = "cover_letter_content_type")
    private String coverLetterContentType;

    @Column(name = "cover_letter_data")
    private byte[] coverLetterData;

    // Stored as the ApplicationStatus constant name, e.g. "UNDER_REVIEW"
    private String status;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Application() {
        // Only for JPA, which creates entities through a no-argument constructor
    }

    // Every new application starts as Applied
    public Application(Integer personId, Integer postId) {
        this(personId, postId, null);
    }

    public Application(Integer personId, Integer postId, String coverLetter) {
        this(personId, postId, coverLetter, null, null, null);
    }

    public Application(Integer personId, Integer postId, String coverLetter, String coverLetterFileName,
                       String coverLetterContentType, byte[] coverLetterData) {
        this.personId = personId;
        this.postId = postId;
        this.coverLetter = coverLetter;
        this.coverLetterFileName = coverLetterFileName;
        this.coverLetterContentType = coverLetterContentType;
        this.coverLetterData = coverLetterData;
        this.status = ApplicationStatus.APPLIED.name();
        this.appliedAt = Instant.now();
        this.updatedAt = this.appliedAt;
    }

    public Long getId() {
        return id;
    }

    public Integer getPersonId() {
        return personId;
    }

    public Integer getPostId() {
        return postId;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public String getCoverLetterFileName() {
        return coverLetterFileName;
    }

    public String getCoverLetterContentType() {
        return coverLetterContentType;
    }

    public byte[] getCoverLetterData() {
        return coverLetterData;
    }

    public boolean hasCoverLetterFile() {
        return coverLetterData != null;
    }

    public ApplicationStatus getStatus() {
        return ApplicationStatus.valueOf(status);
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateStatus(ApplicationStatus newStatus) {
        this.status = newStatus.name();
        this.updatedAt = Instant.now();
    }
}
