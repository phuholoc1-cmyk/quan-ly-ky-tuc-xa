package com.project.base_v1.repository;
import com.project.base_v1.entity.TransferRequest;
import com.project.base_v1.enums.TransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface TransferRequestRepository extends JpaRepository<TransferRequest, UUID>, JpaSpecificationExecutor<TransferRequest> {
    boolean existsByRequestCode(String code);
    boolean existsByUserIdAndStatus(UUID userId, TransferStatus status);
    List<TransferRequest> findByUserIdOrderByCreatedAtDesc(UUID userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from TransferRequest t where t.id=:id")
    Optional<TransferRequest> findByIdForUpdate(@Param("id") UUID id);
}
