package com.project.base_v1.service;

import com.project.base_v1.dto.response.dashboard.DashboardResponse;
import com.project.base_v1.dto.response.dashboard.ReportTableResponse;
import com.project.base_v1.enums.ReportType;
import java.time.LocalDate;
import java.util.UUID;

public interface DashboardReportService {
    DashboardResponse dashboard(LocalDate from, LocalDate to, UUID buildingId, boolean includeAdmin);
    ReportTableResponse report(ReportType type, LocalDate from, LocalDate to, UUID buildingId);
    byte[] exportCsv(ReportType type, LocalDate from, LocalDate to, UUID buildingId);
}
