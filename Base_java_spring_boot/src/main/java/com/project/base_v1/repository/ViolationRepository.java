package com.project.base_v1.repository;
import com.project.base_v1.entity.Violation;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface ViolationRepository extends JpaRepository<Violation, UUID>, JpaSpecificationExecutor<Violation> {
    boolean existsByViolationCode(String code);
    List<Violation> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
