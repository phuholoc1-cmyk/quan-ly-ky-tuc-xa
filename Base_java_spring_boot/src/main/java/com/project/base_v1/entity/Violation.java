package com.project.base_v1.entity;

import com.project.base_v1.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "violations")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class Violation extends BaseAuditEntity {
    @Id UUID id;
    @Column(name="violation_code", nullable=false, unique=true, length=40) String violationCode;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id") User user;
    @Enumerated(EnumType.STRING) @Column(name="violation_type", nullable=false) ViolationType violationType;
    @Column(nullable=false, columnDefinition="TEXT") String description;
    @Column(name="evidence_url", length=1000) String evidenceUrl;
    @Builder.Default @Column(name="fine_amount", nullable=false, precision=15, scale=2) BigDecimal fineAmount = BigDecimal.ZERO;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="invoice_id") Invoice invoice;
    @Column(name="occurred_at", nullable=false) Instant occurredAt;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="recorded_by") User recordedBy;
    @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable=false) ViolationStatus status = ViolationStatus.RECORDED;
    @Column(name="appeal_reason", columnDefinition="TEXT") String appealReason;
    @Column(name="resolution_note", columnDefinition="TEXT") String resolutionNote;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="resolved_by") User resolvedBy;
    @Column(name="resolved_at") Instant resolvedAt;
}
