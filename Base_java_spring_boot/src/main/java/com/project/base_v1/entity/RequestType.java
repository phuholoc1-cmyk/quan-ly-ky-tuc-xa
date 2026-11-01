package com.project.base_v1.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;
import java.util.UUID;

@Entity
@Table(name = "request_types")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@SQLRestriction("deleted_at IS NULL")
public class RequestType extends BaseAuditEntity {
    @Id UUID id;
    @Column(nullable = false, unique = true, length = 40) String code;
    @Column(nullable = false, length = 120) String name;
    @Column(columnDefinition = "TEXT") String description;
    @Builder.Default @Column(nullable = false) boolean active = true;
}
