package com.project.base_v1.dto.response.dashboard;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DashboardResponse(
        LocalDate from,
        LocalDate to,
        UUID buildingId,
        Instant generatedAt,
        StaffKpi staff,
        AdminKpi admin,
        List<BuildingOccupancy> buildings,
        List<MonthlyFinance> monthlyFinance,
        List<StatusCount> violations,
        List<StatusCount> audits
) {
    public record StaffKpi(long activeResidents, long totalRooms, long availableRooms, long totalBeds,
                           long availableBeds, BigDecimal occupancyRate, long pendingRegistrations,
                           long unpaidInvoices, long overdueInvoices, BigDecimal outstandingDebt,
                           long openIncidents, long violationCount) {}

    public record AdminKpi(long totalAccounts, long activeAccounts, long lockedAccounts,
                           long adminAccounts, long staffAccounts, long studentAccounts, long auditEvents) {}

    public record BuildingOccupancy(UUID buildingId, String buildingCode, String buildingName,
                                    long totalBeds, long occupiedBeds, long availableBeds,
                                    BigDecimal occupancyRate) {}

    public record MonthlyFinance(String month, BigDecimal billed, BigDecimal collected, BigDecimal outstanding) {}

    public record StatusCount(String key, String label, long count) {}
}
