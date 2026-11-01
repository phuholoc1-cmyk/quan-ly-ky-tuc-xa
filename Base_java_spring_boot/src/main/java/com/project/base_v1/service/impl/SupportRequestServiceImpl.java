package com.project.base_v1.service.impl;

import com.project.base_v1.dto.request.operation.*;
import com.project.base_v1.dto.response.operation.*;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.*;
import com.project.base_v1.security.CurrentUser;
import com.project.base_v1.service.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.time.Year;
import java.util.*;

@Service
public class SupportRequestServiceImpl implements SupportRequestService {
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final Map<String, String> FILE_TYPES = Map.of(
            "image/jpeg", ".jpg", "image/png", ".png", "application/pdf", ".pdf");

    private final RequestTypeRepository typeRepository;
    private final SupportRequestRepository requestRepository;
    private final RequestAttachmentRepository attachmentRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AuditLogService auditLogService;
    private final SimpMessagingTemplate messagingTemplate;
    private final Path storageDirectory;

    public SupportRequestServiceImpl(RequestTypeRepository typeRepository, SupportRequestRepository requestRepository,
                                     RequestAttachmentRepository attachmentRepository, UserRepository userRepository,
                                     UserProfileRepository profileRepository, AuditLogService auditLogService,
                                     SimpMessagingTemplate messagingTemplate,
                                     @Value("${app.storage.request-attachments:./uploads/requests}") String storageDirectory) {
        this.typeRepository = typeRepository;
        this.requestRepository = requestRepository;
        this.attachmentRepository = attachmentRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.auditLogService = auditLogService;
        this.messagingTemplate = messagingTemplate;
        this.storageDirectory = Paths.get(storageDirectory).toAbsolutePath().normalize();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequestTypeResponse> getTypes() {
        return typeRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(type -> new RequestTypeResponse(type.getId(), type.getCode(), type.getName(), type.getDescription())).toList();
    }

    @Override
    @Transactional
    public SupportRequestResponse create(CreateSupportRequestRequest request) {
        User user = currentUser();
        RequestType type = typeRepository.findByCodeIgnoreCaseAndActiveTrue(request.requestTypeCode().trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.REQUEST_TYPE_NOT_FOUND));
        SupportRequest saved = requestRepository.save(SupportRequest.builder().id(UUID.randomUUID())
                .requestCode(nextCode()).user(user).requestType(type).title(request.title().trim())
                .description(request.description().trim()).priority(request.priority()).status(RequestStatus.PENDING).build());
        auditLogService.log(user.getId(), AuditAction.CREATE_SUPPORT_REQUEST.name());
        messagingTemplate.convertAndSend("/topic/staff/requests", Map.of("type", "REQUEST_CREATED", "id", saved.getId()));
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportRequestResponse> getMine() {
        return requestRepository.findByUserIdOrderByCreatedAtDesc(currentUser().getId()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupportRequestResponse> getAll(RequestStatus status, RequestPriority priority, String keyword, Pageable pageable) {
        Specification<SupportRequest> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (priority != null) predicates.add(cb.equal(root.get("priority"), priority));
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("requestCode")), pattern),
                        cb.like(cb.lower(root.get("title")), pattern), cb.like(cb.lower(root.get("user").get("username")), pattern)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return requestRepository.findAll(specification, pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public SupportRequestResponse process(UUID id, ProcessSupportRequestRequest request) {
        SupportRequest supportRequest = requestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND));
        User staff = currentUser();
        validateTransition(supportRequest.getStatus(), request.status());
        if ((request.status() == RequestStatus.RESOLVED || request.status() == RequestStatus.REJECTED)
                && (request.resolutionNote() == null || request.resolutionNote().isBlank())) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST_TRANSITION);
        }
        if (supportRequest.getAssignedTo() == null) {
            supportRequest.setAssignedTo(staff);
            supportRequest.setAssignedAt(Instant.now());
        }
        supportRequest.setStatus(request.status());
        supportRequest.setResolutionNote(blankToNull(request.resolutionNote()));
        if (request.status() == RequestStatus.RESOLVED || request.status() == RequestStatus.REJECTED) {
            supportRequest.setResolvedBy(staff);
            supportRequest.setResolvedAt(Instant.now());
        }
        SupportRequest saved = requestRepository.save(supportRequest);
        auditLogService.log(staff.getId(), AuditAction.PROCESS_SUPPORT_REQUEST.name());
        notifyUser(saved, "REQUEST_UPDATED");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public SupportRequestResponse reopen(UUID id) {
        SupportRequest supportRequest = requestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND));
        if (supportRequest.getStatus() != RequestStatus.RESOLVED && supportRequest.getStatus() != RequestStatus.REJECTED) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST_TRANSITION);
        }
        supportRequest.setStatus(RequestStatus.PENDING);
        supportRequest.setAssignedTo(null);
        supportRequest.setAssignedAt(null);
        supportRequest.setResolvedBy(null);
        supportRequest.setResolvedAt(null);
        supportRequest.setResolutionNote(null);
        SupportRequest saved = requestRepository.save(supportRequest);
        auditLogService.log(currentUser().getId(), AuditAction.REOPEN_SUPPORT_REQUEST.name());
        notifyUser(saved, "REQUEST_REOPENED");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public RequestAttachmentResponse addAttachment(UUID requestId, MultipartFile file) {
        validateFile(file);
        User actor = currentUser();
        SupportRequest supportRequest = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND));
        assertCanAccess(actor, supportRequest);
        String storedName = UUID.randomUUID() + FILE_TYPES.get(file.getContentType());
        Path target = storageDirectory.resolve(storedName).normalize();
        if (!target.startsWith(storageDirectory)) throw new BusinessException(ErrorCode.REQUEST_ATTACHMENT_INVALID);
        try {
            Files.createDirectories(storageDirectory);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            RequestAttachment saved = attachmentRepository.save(RequestAttachment.builder().id(UUID.randomUUID())
                    .request(supportRequest).uploadedBy(actor).originalName(safeName(file.getOriginalFilename()))
                    .storedName(storedName).contentType(file.getContentType()).fileSize(file.getSize()).build());
            supportRequest.getAttachments().add(saved);
            auditLogService.log(actor.getId(), AuditAction.ADD_REQUEST_ATTACHMENT.name());
            return toAttachment(saved);
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.REQUEST_ATTACHMENT_INVALID);
        } catch (RuntimeException exception) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AttachmentDownload downloadAttachment(UUID attachmentId) {
        RequestAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REQUEST_ATTACHMENT_NOT_FOUND));
        assertCanAccess(currentUser(), attachment.getRequest());
        Path file = storageDirectory.resolve(attachment.getStoredName()).normalize();
        if (!file.startsWith(storageDirectory) || !Files.isRegularFile(file)) {
            throw new BusinessException(ErrorCode.REQUEST_ATTACHMENT_NOT_FOUND);
        }
        return new AttachmentDownload(new FileSystemResource(file), attachment.getOriginalName(), attachment.getContentType());
    }

    private void validateTransition(RequestStatus current, RequestStatus next) {
        boolean valid = current == RequestStatus.PENDING && (next == RequestStatus.PROCESSING || next == RequestStatus.REJECTED)
                || current == RequestStatus.PROCESSING && (next == RequestStatus.RESOLVED || next == RequestStatus.REJECTED);
        if (!valid) throw new BusinessException(ErrorCode.INVALID_REQUEST_TRANSITION);
    }

    private void assertCanAccess(User actor, SupportRequest request) {
        if (actor.getRole() == UserRole.USER && !request.getUser().getId().equals(actor.getId())) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
    }

    private void validateFile(MultipartFile file) {
        String contentType = file == null ? null : file.getContentType();
        if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE
                || contentType == null || !FILE_TYPES.containsKey(contentType)) {
            throw new BusinessException(ErrorCode.REQUEST_ATTACHMENT_INVALID);
        }
    }

    private String nextCode() {
        String code;
        do { code = "YC-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(); }
        while (requestRepository.existsByRequestCode(code));
        return code;
    }

    private User currentUser() {
        return userRepository.findByUsername(CurrentUser.username())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    private void notifyUser(SupportRequest request, String type) {
        messagingTemplate.convertAndSend("/topic/users/" + request.getUser().getId() + "/notifications",
                Map.of("type", type, "id", request.getId(), "status", request.getStatus()));
    }

    private SupportRequestResponse toResponse(SupportRequest request) {
        UserProfile profile = profileRepository.findById(request.getUser().getId()).orElse(null);
        List<RequestAttachmentResponse> attachments = request.getAttachments().stream().map(this::toAttachment).toList();
        return new SupportRequestResponse(request.getId(), request.getRequestCode(), request.getUser().getId(),
                profile == null ? null : profile.getStudentCode(),
                profile == null ? request.getUser().getUsername() : profile.getFullName(),
                request.getRequestType().getCode(), request.getRequestType().getName(), request.getTitle(), request.getDescription(),
                request.getPriority(), request.getStatus(), request.getAssignedTo() == null ? null : request.getAssignedTo().getId(),
                request.getAssignedTo() == null ? null : request.getAssignedTo().getUsername(), request.getResolutionNote(),
                request.getAssignedAt(), request.getResolvedAt(), request.getCreatedAt(), attachments);
    }

    private RequestAttachmentResponse toAttachment(RequestAttachment attachment) {
        return new RequestAttachmentResponse(attachment.getId(), attachment.getOriginalName(), attachment.getContentType(),
                attachment.getFileSize(), "/requests/attachments/" + attachment.getId(), attachment.getCreatedAt());
    }

    private String safeName(String value) {
        String normalized = value == null ? "tep-dinh-kem" : value.replace('\\', '/');
        String safe = normalized.substring(normalized.lastIndexOf('/') + 1).replaceAll("[\\r\\n]", "_");
        return safe.length() > 255 ? safe.substring(safe.length() - 255) : safe;
    }

    private String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
