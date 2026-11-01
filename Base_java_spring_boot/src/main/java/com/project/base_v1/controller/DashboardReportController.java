package com.project.base_v1.controller;

import com.project.base_v1.dto.response.core.ApiResponseSever;
import com.project.base_v1.dto.response.dashboard.DashboardResponse;
import com.project.base_v1.dto.response.dashboard.ReportTableResponse;
import com.project.base_v1.enums.ReportType;
import com.project.base_v1.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','STAFF')")
public class DashboardReportController {
    private final DashboardReportService service;

    @GetMapping("/dashboard")
    public ApiResponseSever<DashboardResponse> dashboard(
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) UUID buildingId,
            Authentication authentication) {
        boolean includeAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        return ApiResponseSever.ok(service.dashboard(from, to, buildingId, includeAdmin));
    }

    @GetMapping("/{type}")
    public ApiResponseSever<ReportTableResponse> report(
            @PathVariable ReportType type,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) UUID buildingId) {
        return ApiResponseSever.ok(service.report(type, from, to, buildingId));
    }

    @GetMapping(value="/{type}/export", produces="text/csv")
    public ResponseEntity<byte[]> export(
            @PathVariable ReportType type,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) UUID buildingId) {
        byte[] content = service.exportCsv(type, from, to, buildingId);
        String fileName = "bao-cao-" + type.name().toLowerCase() + "-" + LocalDate.now() + ".csv";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + fileName + "\"").contentType(new MediaType("text", "csv")).body(content);
    }
}
