package com.project.base_v1.service.impl;

import com.project.base_v1.event.NotificationCreatedEvent;
import com.project.base_v1.repository.NotificationRepository;
import com.project.base_v1.service.NotificationEmailDeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
@RequiredArgsConstructor
public class NotificationEmailCoordinator {
    private final NotificationRepository repository;
    private final NotificationEmailDeliveryService deliveryService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(NotificationCreatedEvent event) {
        deliveryService.deliver(event.notificationId());
    }

    @Scheduled(fixedDelayString = "${app.mail.notification-retry-delay-ms:300000}")
    public void retryFailedDeliveries() {
        repository.findTop20ByEmailDeliveryStatusInAndEmailAttemptCountLessThanOrderByCreatedAtAsc(
                List.of("PENDING", "FAILED"), 3).forEach(item -> deliveryService.deliver(item.getId()));
    }
}
