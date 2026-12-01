package com.example.demo.service;

import com.example.demo.exception.ApplicationException;
import com.example.demo.model.Notification;
import com.example.demo.model.NotificationPreference;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.NotificationPreferenceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class NotificationService {

    // Notification types; the notifications page (notifications.js, shell.js) shows only these
    public static final String APPLICATION_STATUS_UPDATED = "APPLICATION_STATUS_UPDATED";
    public static final String INTERVIEW_INVITATION = "INTERVIEW_INVITATION";
    public static final String DEADLINE_REMINDER = "DEADLINE_REMINDER";
    public static final String NEW_APPLICATION = "NEW_APPLICATION";

    private final NotificationPreferenceRepository preferences;
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications, NotificationPreferenceRepository preferences) {
        this.notifications = notifications;
        this.preferences = preferences;
    }

    @Transactional(readOnly = true)
    public List<PreferenceResponse> preferences(String role, Integer userId) {
        Map<String, Boolean> saved = new HashMap<>();
        preferences.findByRecipientRoleAndRecipientId(role, userId)
                .forEach(preference -> saved.put(preference.getType(), preference.isEnabled()));
        return supportedTypes(role).stream()
                .map(type -> new PreferenceResponse(type, saved.getOrDefault(type, true)))
                .toList();
    }

    @Transactional
    public List<PreferenceResponse> updatePreferences(
            String role, Integer userId, List<PreferenceUpdate> updates) {
        if (updates == null) {
            throw new ApplicationException("Notification preferences are required.");
        }

        List<String> supported = supportedTypes(role);
        Set<String> seen = new HashSet<>();
        List<NotificationPreference> changed = new ArrayList<>();
        for (PreferenceUpdate update : updates) {
            if (update == null || !supported.contains(update.type()) || !seen.add(update.type())) {
                throw new ApplicationException("One or more notification categories are invalid.");
            }
            NotificationPreference preference = preferences
                    .findByRecipientRoleAndRecipientIdAndType(role, userId, update.type())
                    .orElseGet(() -> new NotificationPreference(role, userId, update.type(), true));
            preference.setEnabled(update.enabled());
            changed.add(preference);
        }
        preferences.saveAll(changed);
        return preferences(role, userId);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(String role, Integer userId, boolean unreadOnly) {
        List<Notification> records = unreadOnly
                ? notifications.findByRecipientRoleAndRecipientIdAndReadAtIsNullOrderByCreatedAtDesc(role, userId)
                : notifications.findByRecipientRoleAndRecipientIdOrderByCreatedAtDesc(role, userId);
        return records.stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(String role, Integer userId) {
        return notifications.countByRecipientRoleAndRecipientIdAndReadAtIsNull(role, userId);
    }

    @Transactional
    public NotificationResponse markRead(String role, Integer userId, Long notificationId) {
        Notification notification = notifications.findByIdAndRecipientRoleAndRecipientId(
                        notificationId, role, userId)
                .orElseThrow(() -> new ApplicationException(HttpStatus.NOT_FOUND, "Notification not found."));
        notification.markRead();
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(String role, Integer userId) {
        List<Notification> unread = notifications
                .findByRecipientRoleAndRecipientIdAndReadAtIsNullOrderByCreatedAtDesc(role, userId);
        unread.forEach(Notification::markRead);
        notifications.saveAll(unread);
        return unread.size();
    }

    @Transactional
    public Optional<Notification> create(String role, Integer userId, String title, String message,
                                        String type, String link, String deduplicationKey) {
        if (!isEnabled(role, userId, type)) {
            return Optional.empty();
        }
        if (deduplicationKey != null) {
            Notification existing = notifications.findByDeduplicationKey(deduplicationKey).orElse(null);
            if (existing != null) {
                return Optional.of(existing);
            }
        }

        try {
            return Optional.of(notifications.saveAndFlush(new Notification(
                    role, userId, title, message, type, link, deduplicationKey)));
        } catch (DataIntegrityViolationException exception) {
            if (deduplicationKey != null) {
                return Optional.of(notifications.findByDeduplicationKey(deduplicationKey).orElseThrow(() -> exception));
            }
            throw exception;
        }
    }

    private boolean isEnabled(String role, Integer userId, String type) {
        if (!supportedTypes(role).contains(type)) {
            throw new ApplicationException("Notification category is invalid for this account role.");
        }
        return preferences.findByRecipientRoleAndRecipientIdAndType(role, userId, type)
                .map(NotificationPreference::isEnabled)
                .orElse(true);
    }

    private static List<String> supportedTypes(String role) {
        if ("Job Seeker".equals(role)) {
            return List.of(APPLICATION_STATUS_UPDATED, INTERVIEW_INVITATION, DEADLINE_REMINDER);
        }
        if ("Recruiter".equals(role)) {
            return List.of(NEW_APPLICATION);
        }
        throw new ApplicationException("Unsupported account role.");
    }

    public record PreferenceResponse(String type, boolean enabled) {
    }

    public record PreferenceUpdate(String type, boolean enabled) {
    }

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            String type,
            String link,
            Instant createdAt,
            boolean read,
            Instant readAt
    ) {
        private static NotificationResponse from(Notification notification) {
            return new NotificationResponse(
                    notification.getId(),
                    notification.getTitle(),
                    notification.getMessage(),
                    notification.getType(),
                    notification.getLink(),
                    notification.getCreatedAt(),
                    notification.isRead(),
                    notification.getReadAt());
        }
    }
}
