package com.project.base_v1.service;
import com.project.base_v1.dto.response.operation.NotificationResponse;
import com.project.base_v1.entity.User;
import java.util.*;
public interface NotificationService {
    void create(User user, String title, String content, String type, UUID referenceId);
    List<NotificationResponse> getMine();
    long unreadCount();
    NotificationResponse markRead(UUID id);
    void markAllRead();
}
