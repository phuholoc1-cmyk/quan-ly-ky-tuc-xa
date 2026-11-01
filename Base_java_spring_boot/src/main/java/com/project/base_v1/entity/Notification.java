package com.project.base_v1.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "notifications")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class Notification extends BaseAuditEntity {
    @Id UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id") User user;
    @Column(nullable=false, length=200) String title;
    @Column(nullable=false, columnDefinition="TEXT") String content;
    @Column(name="notification_type", nullable=false, length=40) String notificationType;
    @Column(name="reference_id") UUID referenceId;
    @Builder.Default @Column(name="is_read", nullable=false) boolean read = false;
    @Column(name="read_at") Instant readAt;
    @Builder.Default @Column(name="email_delivery_status", nullable=false, length=20) String emailDeliveryStatus = "PENDING";
    @Builder.Default @Column(name="email_attempt_count", nullable=false) int emailAttemptCount = 0;
    @Column(name="email_last_error", length=1000) String emailLastError;
    @Column(name="email_sent_at") Instant emailSentAt;
}
