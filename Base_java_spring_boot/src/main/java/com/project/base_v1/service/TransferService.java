package com.project.base_v1.service;
import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.TransferResponse;
import com.project.base_v1.enums.TransferStatus;
import org.springframework.data.domain.*;
import java.util.*;
public interface TransferService {
    TransferResponse create(CreateTransferRequest request);
    List<TransferResponse> getMine();
    Page<TransferResponse> getAll(TransferStatus status, Pageable pageable);
    TransferResponse review(UUID id, ReviewTransferRequest request);
}
