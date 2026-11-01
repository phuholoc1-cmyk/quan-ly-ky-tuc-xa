package com.project.base_v1.repository;
import com.project.base_v1.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);
    long countByUserIdAndReadFalse(UUID userId);
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);
    List<Notification> findByUserIdAndReadFalse(UUID userId);
    List<Notification> findTop20ByEmailDeliveryStatusInAndEmailAttemptCountLessThanOrderByCreatedAtAsc(
            Collection<String> statuses, int maxAttempts);
}
