package com.project.base_v1.repository;
import com.project.base_v1.entity.ReturnRequest;
import com.project.base_v1.enums.ReturnStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, UUID>, JpaSpecificationExecutor<ReturnRequest> {
    boolean existsByRequestCode(String code);
    boolean existsByUserIdAndStatusIn(UUID userId, Collection<ReturnStatus> statuses);
    List<ReturnRequest> findByUserIdOrderByCreatedAtDesc(UUID userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReturnRequest r where r.id=:id")
    Optional<ReturnRequest> findByIdForUpdate(@Param("id") UUID id);
}
