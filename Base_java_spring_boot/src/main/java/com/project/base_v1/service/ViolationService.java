package com.project.base_v1.service;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.ViolationResponse;
import com.project.base_v1.enums.ViolationStatus;
import org.springframework.data.domain.*;
import java.util.*;
public interface ViolationService {
    ViolationResponse create(CreateViolationRequest request);
    List<ViolationResponse> getMine();
    Page<ViolationResponse> getAll(ViolationStatus status, Pageable pageable);
    ViolationResponse appeal(UUID id, AppealViolationRequest request);
    ViolationResponse resolve(UUID id, ResolveViolationRequest request);
}
