package com.project.base_v1.service.impl;

import com.project.base_v1.entity.Notification;
import com.project.base_v1.repository.NotificationRepository;
import com.project.base_v1.service.NotificationEmailDeliveryService;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationEmailDeliveryServiceImpl implements NotificationEmailDeliveryService {
    private static final int MAX_ATTEMPTS = 3;
    private final NotificationRepository repository;
    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}") boolean enabled;
    @Value("${app.mail.from:KTX UET <no-reply@localhost>}") String from;

    @Override
    @Transactional
    public void deliver(UUID notificationId) {
        Notification notification = repository.findById(notificationId).orElse(null);
        if (notification == null || "SENT".equals(notification.getEmailDeliveryStatus())
                || "NOT_REQUESTED".equals(notification.getEmailDeliveryStatus())
                || notification.getEmailAttemptCount() >= MAX_ATTEMPTS) return;
        if (!enabled) {
            notification.setEmailDeliveryStatus("NOT_REQUESTED");
            repository.save(notification);
            return;
        }
        notification.setEmailAttemptCount(notification.getEmailAttemptCount() + 1);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(notification.getUser().getEmail());
            helper.setSubject(notification.getTitle());
            helper.setText("<h2>" + HtmlUtils.htmlEscape(notification.getTitle()) + "</h2><p>"
                    + HtmlUtils.htmlEscape(notification.getContent()) + "</p><p>Vui lòng đăng nhập cổng KTX để xem chi tiết.</p>", true);
            mailSender.send(message);
            notification.setEmailDeliveryStatus("SENT");
            notification.setEmailLastError(null);
            notification.setEmailSentAt(Instant.now());
        } catch (Exception exception) {
            notification.setEmailDeliveryStatus("FAILED");
            String message = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
            notification.setEmailLastError(message.substring(0, Math.min(message.length(), 1000)));
        }
        repository.save(notification);
    }
}
