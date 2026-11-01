package com.project.base_v1.controller;

import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.operation.*;
import com.project.base_v1.enums.RequestPriority;
import com.project.base_v1.enums.RequestStatus;
import com.project.base_v1.service.SupportRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/requests")
@RequiredArgsConstructor
public class SupportRequestController {
    private final SupportRequestService service;

    @GetMapping("/types")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'USER')")
    public ApiResponseSever<List<RequestTypeResponse>> types() { return ApiResponseSever.ok(service.getTypes()); }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ApiResponseSever<SupportRequestResponse> create(@Valid @RequestBody CreateSupportRequestRequest request) {
        return ApiResponseSever.ok(service.create(request));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('USER')")
    public ApiResponseSever<List<SupportRequestResponse>> mine() { return ApiResponseSever.ok(service.getMine()); }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ApiResponseSever<Page<SupportRequestResponse>> all(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) RequestPriority priority,
            @RequestParam(required = false) String keyword,
            @ParameterObject Pageable pageable) {
        return ApiResponseSever.ok(service.getAll(status, priority, keyword, pageable));
    }

    @PatchMapping("/{id}/process")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ApiResponseSever<SupportRequestResponse> process(
            @PathVariable UUID id, @Valid @RequestBody ProcessSupportRequestRequest request) {
        return ApiResponseSever.ok(service.process(id, request));
    }

    @PatchMapping("/{id}/reopen")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ApiResponseSever<SupportRequestResponse> reopen(@PathVariable UUID id) {
        return ApiResponseSever.ok(service.reopen(id));
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'USER')")
    public ApiResponseSever<RequestAttachmentResponse> attachment(
            @PathVariable UUID id, @RequestParam("file") MultipartFile file) {
        return ApiResponseSever.ok(service.addAttachment(id, file));
    }

    @GetMapping("/attachments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF', 'USER')")
    public ResponseEntity<org.springframework.core.io.Resource> download(@PathVariable UUID id) {
        SupportRequestService.AttachmentDownload file = service.downloadAttachment(id);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(file.originalName(), StandardCharsets.UTF_8).build();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString()).body(file.resource());
    }
}
