package com.project.base_v1.service;

import com.project.base_v1.dto.request.operation.CreateSupportRequestRequest;
import com.project.base_v1.dto.request.operation.ProcessSupportRequestRequest;
import com.project.base_v1.dto.response.operation.*;
import com.project.base_v1.enums.RequestPriority;
import com.project.base_v1.enums.RequestStatus;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.UUID;

public interface SupportRequestService {
    List<RequestTypeResponse> getTypes();
    SupportRequestResponse create(CreateSupportRequestRequest request);
    List<SupportRequestResponse> getMine();
    Page<SupportRequestResponse> getAll(RequestStatus status, RequestPriority priority, String keyword, Pageable pageable);
    SupportRequestResponse process(UUID id, ProcessSupportRequestRequest request);
    SupportRequestResponse reopen(UUID id);
    RequestAttachmentResponse addAttachment(UUID requestId, MultipartFile file);
    AttachmentDownload downloadAttachment(UUID attachmentId);

    record AttachmentDownload(Resource resource, String originalName, String contentType) {}
}
