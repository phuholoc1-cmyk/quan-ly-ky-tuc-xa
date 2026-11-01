package com.project.base_v1.repository;

import com.project.base_v1.entity.RequestType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RequestTypeRepository extends JpaRepository<RequestType, UUID> {
    Optional<RequestType> findByCodeIgnoreCaseAndActiveTrue(String code);
    List<RequestType> findByActiveTrueOrderByNameAsc();
}
