package com.example.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "notification_preference", uniqueConstraints = @UniqueConstraint(
        columnNames = {"recipient_role", "recipient_id", "type"}))
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_role", nullable = false, length = 20)
    private String recipientRole;

    @Column(name = "recipient_id", nullable = false)
    private Integer recipientId;

    @Column(nullable = false, length = 40)
    private String type;

    @Column(nullable = false)
    private boolean enabled;

    protected NotificationPreference() {
        // Required by JPA.
    }

    public NotificationPreference(String recipientRole, Integer recipientId, String type, boolean enabled) {
        this.recipientRole = recipientRole;
        this.recipientId = recipientId;
        this.type = type;
        this.enabled = enabled;
    }

    public String getType() {
        return type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
