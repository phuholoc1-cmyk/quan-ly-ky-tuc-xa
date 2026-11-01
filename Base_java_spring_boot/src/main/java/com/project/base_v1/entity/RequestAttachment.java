package com.project.base_v1.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.util.UUID;

@Entity
@Table(name = "request_attachments")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class RequestAttachment extends BaseAuditEntity {
    @Id UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "request_id") SupportRequest request;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "uploaded_by") User uploadedBy;
    @Column(name = "original_name", nullable = false, length = 255) String originalName;
    @Column(name = "stored_name", nullable = false, unique = true, length = 255) String storedName;
    @Column(name = "content_type", nullable = false, length = 100) String contentType;
    @Column(name = "file_size", nullable = false) long fileSize;
}
