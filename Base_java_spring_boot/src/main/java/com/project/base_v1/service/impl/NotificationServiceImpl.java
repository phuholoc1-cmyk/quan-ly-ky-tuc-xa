package com.project.base_v1.service.impl;

import com.project.base_v1.dto.response.operation.NotificationResponse;
import com.project.base_v1.entity.*;
import com.project.base_v1.event.NotificationCreatedEvent;
import com.project.base_v1.enums.AuditAction;
import com.project.base_v1.exception.*;
import com.project.base_v1.repository.*;
import com.project.base_v1.security.CurrentUser;
import com.project.base_v1.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

@Service @RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ApplicationEventPublisher eventPublisher;

    @Override @Transactional
    public void create(User user, String title, String content, String type, UUID referenceId) {
        Notification saved = repository.save(Notification.builder().id(UUID.randomUUID()).user(user)
                .title(title).content(content).notificationType(type).referenceId(referenceId).build());
        messagingTemplate.convertAndSend("/topic/users/" + user.getId() + "/notifications", toResponse(saved));
        eventPublisher.publishEvent(new NotificationCreatedEvent(saved.getId()));
    }

    @Override @Transactional(readOnly=true)
    public List<NotificationResponse> getMine() {
        return repository.findByUserIdOrderByCreatedAtDesc(currentUser().getId()).stream().map(this::toResponse).toList();
    }

    @Override @Transactional(readOnly=true)
    public long unreadCount() { return repository.countByUserIdAndReadFalse(currentUser().getId()); }

    @Override @Transactional
    public NotificationResponse markRead(UUID id) {
        User user = currentUser();
        Notification notification = repository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
        if (!notification.isRead()) { notification.setRead(true); notification.setReadAt(Instant.now()); }
        auditLogService.log(user.getId(), AuditAction.MARK_NOTIFICATION_READ.name());
        return toResponse(repository.save(notification));
    }

    @Override @Transactional
    public void markAllRead() {
        User user = currentUser();
        List<Notification> notifications = repository.findByUserIdAndReadFalse(user.getId());
        Instant now = Instant.now();
        notifications.forEach(item -> { item.setRead(true); item.setReadAt(now); });
        repository.saveAll(notifications);
        if (!notifications.isEmpty()) auditLogService.log(user.getId(), AuditAction.MARK_NOTIFICATION_READ.name());
    }

    private User currentUser() {
        return userRepository.findByUsername(CurrentUser.username())
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
    private NotificationResponse toResponse(Notification item) {
        return new NotificationResponse(item.getId(), item.getTitle(), item.getContent(), item.getNotificationType(),
                item.getReferenceId(), item.isRead(), item.getReadAt(), item.getEmailDeliveryStatus(), item.getCreatedAt());
    }
}
