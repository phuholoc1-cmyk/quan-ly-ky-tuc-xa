package com.project.base_v1.entity;

import com.project.base_v1.enums.RequestPriority;
import com.project.base_v1.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "requests")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class SupportRequest extends BaseAuditEntity {
    @Id UUID id;
    @Column(name = "request_code", nullable = false, unique = true, length = 40) String requestCode;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "request_type_id") RequestType requestType;
    @Column(nullable = false, length = 200) String title;
    @Column(nullable = false, columnDefinition = "TEXT") String description;
    @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable = false) RequestPriority priority = RequestPriority.NORMAL;
    @Builder.Default @Enumerated(EnumType.STRING) @Column(nullable = false) RequestStatus status = RequestStatus.PENDING;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "assigned_to") User assignedTo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "resolved_by") User resolvedBy;
    @Column(name = "resolution_note", columnDefinition = "TEXT") String resolutionNote;
    @Column(name = "assigned_at") Instant assignedAt;
    @Column(name = "resolved_at") Instant resolvedAt;
    @Builder.Default @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    List<RequestAttachment> attachments = new ArrayList<>();
}
