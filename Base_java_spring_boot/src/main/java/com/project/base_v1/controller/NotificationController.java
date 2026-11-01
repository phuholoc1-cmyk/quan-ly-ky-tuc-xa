package com.project.base_v1.controller;
import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.operation.NotificationResponse;
import com.project.base_v1.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/notifications") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','STAFF','USER')")
public class NotificationController {
    private final NotificationService service;
    @GetMapping public ApiResponseSever<List<NotificationResponse>> mine() { return ApiResponseSever.ok(service.getMine()); }
    @GetMapping("/unread-count") public ApiResponseSever<Long> unreadCount() { return ApiResponseSever.ok(service.unreadCount()); }
    @PatchMapping("/{id}/read") public ApiResponseSever<NotificationResponse> read(@PathVariable UUID id) { return ApiResponseSever.ok(service.markRead(id)); }
    @PatchMapping("/read-all") public ApiResponseSever<Void> readAll() { service.markAllRead(); return ApiResponseSever.ok(null); }
}
