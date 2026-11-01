package com.project.base_v1.service.impl;

import com.project.base_v1.dto.response.audit.AuditLogResponse;
import com.project.base_v1.entity.AuditLog;
import com.project.base_v1.enums.AuditAction;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.repository.AuditLogRepository;
import com.project.base_v1.service.AuditLogService;
import com.project.base_v1.service.AuditLogWebSocketService;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuditLogServiceImpl implements AuditLogService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_EXPORT_ROWS = 10_000;
    private static final Set<String> ALLOWED_SORTS = Set.of("createdAt", "action", "userId");

    AuditLogRepository auditLogRepository;
    AuditLogWebSocketService webSocketService;

    @Override
    @Transactional
    @CacheEvict(cacheNames = "dashboard_reports", allEntries = true)
    public void log(UUID userId, String action, String entityType, UUID entityId, String oldValue, String newValue) {
        RequestMetadata metadata = requestMetadata();
        AuditLog log = AuditLog.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .action(action)
                .entityType(blankToNull(entityType))
                .entityId(entityId)
                .oldValue(blankToNull(oldValue))
                .newValue(blankToNull(newValue))
                .ipAddress(metadata.ipAddress())
                .userAgent(metadata.userAgent())
                .createdAt(Instant.now())
                .build();
        AuditLog saved = auditLogRepository.save(log);
        webSocketService.push(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(String keyword, String action, UUID userId,
                                         LocalDate from, LocalDate to, Pageable pageable) {
        validateRange(from, to);
        return auditLogRepository.findAll(specification(keyword, action, userId, from, to), sanitize(pageable))
                .map(this::toResponse);
    }

    @Override
    public List<String> actions() {
        return Arrays.stream(AuditAction.values()).map(Enum::name).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportCsv(String keyword, String action, UUID userId, LocalDate from, LocalDate to) {
        validateRange(from, to);
        Page<AuditLog> page = auditLogRepository.findAll(specification(keyword, action, userId, from, to),
                PageRequest.of(0, MAX_EXPORT_ROWS, Sort.by(Sort.Direction.DESC, "createdAt")));
        StringBuilder csv = new StringBuilder("Thời gian,Người thực hiện,Email,Hành động,Đối tượng,ID đối tượng,Địa chỉ IP,Thiết bị\r\n");
        page.getContent().stream().map(this::toResponse).forEach(item -> csv
                .append(cell(item.createdAt())).append(',')
                .append(cell(item.username())).append(',')
                .append(cell(item.email())).append(',')
                .append(cell(item.action())).append(',')
                .append(cell(item.entityType())).append(',')
                .append(cell(item.entityId())).append(',')
                .append(cell(item.ipAddress())).append(',')
                .append(cell(item.userAgent())).append("\r\n"));
        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private Specification<AuditLog> specification(String keyword, String action, UUID userId,
                                                   LocalDate from, LocalDate to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                var user = root.join("user", JoinType.LEFT);
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("action")), pattern),
                        cb.like(cb.lower(user.get("username")), pattern),
                        cb.like(cb.lower(user.get("email")), pattern),
                        cb.like(cb.lower(root.get("entityType")), pattern)
                ));
            }
            if (action != null && !action.isBlank()) predicates.add(cb.equal(root.get("action"), action.trim()));
            if (userId != null) predicates.add(cb.equal(root.get("userId"), userId));
            ZoneId zone = ZoneId.of("Asia/Bangkok");
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay(zone).toInstant()));
            if (to != null) predicates.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay(zone).toInstant()));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Pageable sanitize(Pageable pageable) {
        int page = Math.max(0, pageable.getPageNumber());
        int size = Math.max(1, Math.min(MAX_PAGE_SIZE, pageable.getPageSize()));
        List<Sort.Order> orders = pageable.getSort().stream()
                .filter(order -> ALLOWED_SORTS.contains(order.getProperty()))
                .toList();
        Sort sort = orders.isEmpty() ? Sort.by(Sort.Direction.DESC, "createdAt") : Sort.by(orders);
        return PageRequest.of(page, size, sort);
    }

    private void validateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && (from.isAfter(to) || from.plusYears(5).isBefore(to))) {
            throw new BusinessException(ErrorCode.INVALID_REPORT_RANGE);
        }
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getUserId(),
                log.getUser() == null ? "Hệ thống" : log.getUser().getUsername(),
                log.getUser() == null ? null : log.getUser().getEmail(),
                log.getAction(), log.getEntityType(), log.getEntityId(),
                log.getIpAddress(), log.getUserAgent(), log.getCreatedAt());
    }

    private RequestMetadata requestMetadata() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return new RequestMetadata(null, null);
        }
        HttpServletRequest request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded == null || forwarded.isBlank()
                ? request.getRemoteAddr()
                : forwarded.split(",", 2)[0].trim();
        return new RequestMetadata(limit(ip, 64), limit(request.getHeader("User-Agent"), 500));
    }

    private String limit(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String cell(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return '"' + text.replace("\"", "\"\"") + '"';
    }

    private record RequestMetadata(String ipAddress, String userAgent) {}
}
