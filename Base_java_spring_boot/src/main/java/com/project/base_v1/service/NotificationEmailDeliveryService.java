package com.project.base_v1.service;

import java.util.UUID;

public interface NotificationEmailDeliveryService {
    void deliver(UUID notificationId);
}
