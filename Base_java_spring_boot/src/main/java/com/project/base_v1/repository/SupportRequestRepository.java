package com.project.base_v1.repository;

import com.project.base_v1.entity.SupportRequest;
import com.project.base_v1.enums.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupportRequestRepository extends JpaRepository<SupportRequest, UUID>, JpaSpecificationExecutor<SupportRequest> {
    boolean existsByRequestCode(String code);
    @EntityGraph(attributePaths = {"requestType", "assignedTo", "resolvedBy", "attachments"})
    List<SupportRequest> findByUserIdOrderByCreatedAtDesc(UUID userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SupportRequest r where r.id=:id")
    Optional<SupportRequest> findByIdForUpdate(@Param("id") UUID id);
    @EntityGraph(attributePaths = {"user", "requestType", "assignedTo", "resolvedBy", "attachments"})
    @Query("select r from SupportRequest r where r.id=:id")
    Optional<SupportRequest> findDetailedById(@Param("id") UUID id);
}
