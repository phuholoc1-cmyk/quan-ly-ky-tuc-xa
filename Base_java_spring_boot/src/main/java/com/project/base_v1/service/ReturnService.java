package com.project.base_v1.service;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.ReturnResponse;
import com.project.base_v1.enums.ReturnStatus;
import org.springframework.data.domain.*;
import java.util.*;
public interface ReturnService {
    ReturnResponse create(CreateReturnRequest request);
    List<ReturnResponse> getMine();
    Page<ReturnResponse> getAll(ReturnStatus status, Pageable pageable);
    ReturnResponse review(UUID id, ReviewReturnRequest request);
}
