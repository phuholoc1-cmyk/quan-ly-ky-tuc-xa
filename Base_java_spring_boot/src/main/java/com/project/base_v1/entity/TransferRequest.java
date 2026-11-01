package com.project.base_v1.entity;

import com.project.base_v1.enums.TransferStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name = "transfer_requests")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class TransferRequest extends BaseAuditEntity {
    @Id UUID id;
    @Column(name="request_code", nullable=false, unique=true, length=40) String requestCode;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id") User user;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="from_assignment_id") RoomAssignment fromAssignment;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requested_room_id") Room requestedRoom;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="target_bed_id") Bed targetBed;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="new_assignment_id") RoomAssignment newAssignment;
    @Column(nullable=false, columnDefinition="TEXT") String reason;
    @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable=false) TransferStatus status = TransferStatus.PENDING;
    @Column(name="review_note", columnDefinition="TEXT") String reviewNote;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reviewed_by") User reviewedBy;
    @Column(name="reviewed_at") Instant reviewedAt;
}
