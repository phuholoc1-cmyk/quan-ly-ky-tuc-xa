package com.project.base_v1.entity;

import com.project.base_v1.enums.ReturnStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity @Table(name = "return_requests")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class ReturnRequest extends BaseAuditEntity {
    @Id UUID id;
    @Column(name="request_code", nullable=false, unique=true, length=40) String requestCode;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id") User user;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="assignment_id") RoomAssignment assignment;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="contract_id") Contract contract;
    @Column(name="requested_return_date", nullable=false) LocalDate requestedReturnDate;
    @Column(columnDefinition="TEXT") String reason;
    @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable=false) ReturnStatus status = ReturnStatus.PENDING;
    @Column(name="inspection_note", columnDefinition="TEXT") String inspectionNote;
    @Builder.Default @Column(name="additional_charge", nullable=false, precision=15, scale=2) BigDecimal additionalCharge = BigDecimal.ZERO;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="charge_invoice_id") Invoice chargeInvoice;
    @Column(name="review_note", columnDefinition="TEXT") String reviewNote;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reviewed_by") User reviewedBy;
    @Column(name="reviewed_at") Instant reviewedAt;
    @Column(name="completed_at") Instant completedAt;
}
