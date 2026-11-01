package com.project.base_v1.dto.response.dashboard;

import com.project.base_v1.enums.ReportType;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ReportTableResponse(ReportType type, LocalDate from, LocalDate to, UUID buildingId,
                                  List<Column> columns, List<Map<String, Object>> rows, int totalRows) {
    public record Column(String key, String label) {}
}
