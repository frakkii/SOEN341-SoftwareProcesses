package com.example.demo.repository;

import com.example.demo.model.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {

    List<NotificationPreference> findByRecipientRoleAndRecipientId(String recipientRole, Integer recipientId);

    Optional<NotificationPreference> findByRecipientRoleAndRecipientIdAndType(
            String recipientRole, Integer recipientId, String type);
}
