package com.project.base_v1.service;

import com.project.base_v1.dto.request.operation.CreateSupportRequestRequest;
import com.project.base_v1.dto.request.operation.ProcessSupportRequestRequest;
import com.project.base_v1.entity.*;
import com.project.base_v1.enums.*;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.*;
import com.project.base_v1.service.impl.SupportRequestServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupportRequestServiceTest {
    @Mock RequestTypeRepository typeRepository;
    @Mock SupportRequestRepository requestRepository;
    @Mock RequestAttachmentRepository attachmentRepository;
    @Mock UserRepository userRepository;
    @Mock UserProfileRepository profileRepository;
    @Mock AuditLogService auditLogService;
    @Mock SimpMessagingTemplate messagingTemplate;
    @TempDir Path storage;
    User student;
    User staff;

    @BeforeEach
    void setup() {
        student = User.builder().id(UUID.randomUUID()).username("student").email("student@ktx.test")
                .password("encoded").role(UserRole.USER).build();
        staff = User.builder().id(UUID.randomUUID()).username("staff").email("staff@ktx.test")
                .password("encoded").role(UserRole.STAFF).build();
    }

    @Test
    void createRequest_defaultsToPendingAndCurrentStudent() {
        authenticate("student");
        RequestType type = RequestType.builder().id(UUID.randomUUID()).code("INCIDENT").name("Báo sự cố").build();
        when(userRepository.findByUsername("student")).thenReturn(Optional.of(student));
        when(typeRepository.findByCodeIgnoreCaseAndActiveTrue("INCIDENT")).thenReturn(Optional.of(type));
        when(requestRepository.existsByRequestCode(any())).thenReturn(false);
        when(requestRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(profileRepository.findById(student.getId())).thenReturn(Optional.empty());

        var response = service().create(new CreateSupportRequestRequest(
                "INCIDENT", "Hỏng đèn", "Đèn trong phòng không sáng", RequestPriority.HIGH));

        assertEquals(RequestStatus.PENDING, response.status());
        assertEquals(student.getId(), response.userId());
        assertEquals("INCIDENT", response.requestTypeCode());
        verify(auditLogService).log(student.getId(), AuditAction.CREATE_SUPPORT_REQUEST.name());
    }

    @Test
    void staffProcessing_assignsHandlerAndRejectsSkippedTransition() {
        authenticate("staff");
        SupportRequest request = supportRequest(RequestStatus.PENDING, student);
        when(userRepository.findByUsername("staff")).thenReturn(Optional.of(staff));
        when(requestRepository.findByIdForUpdate(request.getId())).thenReturn(Optional.of(request));

        BusinessException skipped = assertThrows(BusinessException.class, () -> service().process(request.getId(),
                new ProcessSupportRequestRequest(RequestStatus.RESOLVED, "Đã xong")));
        assertEquals(ErrorCode.INVALID_REQUEST_TRANSITION, skipped.getErrorCode());

        when(requestRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(profileRepository.findById(student.getId())).thenReturn(Optional.empty());
        var processing = service().process(request.getId(), new ProcessSupportRequestRequest(RequestStatus.PROCESSING, null));
        assertEquals(RequestStatus.PROCESSING, processing.status());
        assertEquals(staff.getId(), processing.assignedToId());
        assertNotNull(processing.assignedAt());
    }

    @Test
    void studentCannotDownloadAnotherStudentsAttachment() {
        User owner = User.builder().id(UUID.randomUUID()).username("owner").email("owner@ktx.test")
                .password("encoded").role(UserRole.USER).build();
        authenticate("student");
        SupportRequest request = supportRequest(RequestStatus.PENDING, owner);
        RequestAttachment attachment = RequestAttachment.builder().id(UUID.randomUUID()).request(request).uploadedBy(owner)
                .originalName("proof.png").storedName("proof.png").contentType("image/png").fileSize(10).build();
        when(userRepository.findByUsername("student")).thenReturn(Optional.of(student));
        when(attachmentRepository.findById(attachment.getId())).thenReturn(Optional.of(attachment));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service().downloadAttachment(attachment.getId()));

        assertEquals(ErrorCode.ACCESS_DENIED, error.getErrorCode());
    }

    private SupportRequest supportRequest(RequestStatus status, User owner) {
        return SupportRequest.builder().id(UUID.randomUUID()).requestCode("YC-TEST").user(owner)
                .requestType(RequestType.builder().id(UUID.randomUUID()).code("INCIDENT").name("Báo sự cố").build())
                .title("Sự cố").description("Mô tả").priority(RequestPriority.NORMAL).status(status).build();
    }

    private SupportRequestServiceImpl service() {
        return new SupportRequestServiceImpl(typeRepository, requestRepository, attachmentRepository, userRepository,
                profileRepository, auditLogService, messagingTemplate, storage.toString());
    }

    private void authenticate(String username) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(username, null));
    }
}
