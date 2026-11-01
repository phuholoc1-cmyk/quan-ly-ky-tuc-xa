package com.project.base_v1.service.impl;

import com.project.base_v1.dto.response.dashboard.DashboardResponse;
import com.project.base_v1.dto.response.dashboard.ReportTableResponse;
import com.project.base_v1.enums.ReportType;
import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import com.project.base_v1.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardReportServiceImpl implements DashboardReportService {
    private static final ZoneId REPORT_ZONE = ZoneId.of("Asia/Bangkok");
    private static final int MAX_RANGE_YEARS = 5;
    private final NamedParameterJdbcTemplate jdbc;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "dashboard_reports", key = "#from + ':' + #to + ':' + (#buildingId == null ? 'all' : #buildingId) + ':' + #includeAdmin")
    public DashboardResponse dashboard(LocalDate from, LocalDate to, UUID buildingId, boolean includeAdmin) {
        Range range = range(from, to);
        MapSqlParameterSource params = parameters(range, buildingId);

        Map<String, Object> facility = one("""
                SELECT COUNT(*) AS total_rooms,
                       SUM(CASE WHEN r.status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_rooms
                FROM rooms r
                WHERE r.deleted_at IS NULL""" + building("r", buildingId), params);
        Map<String, Object> beds = one("""
                SELECT COUNT(*) AS total_beds,
                       SUM(CASE WHEN b.status = 'AVAILABLE' THEN 1 ELSE 0 END) AS available_beds
                FROM beds b JOIN rooms r ON r.id = b.room_id
                WHERE b.deleted_at IS NULL AND r.deleted_at IS NULL""" + building("r", buildingId), params);
        long residents = scalarLong("""
                SELECT COUNT(DISTINCT ra.user_id)
                FROM room_assignments ra JOIN beds b ON b.id = ra.bed_id JOIN rooms r ON r.id = b.room_id
                WHERE ra.status = 'ACTIVE' AND ra.deleted_at IS NULL""" + building("r", buildingId), params);
        long totalBeds = number(beds.get("total_beds"));
        long availableBeds = number(beds.get("available_beds"));

        long pendingRegistrations = scalarLong("""
                SELECT COUNT(*) FROM registrations rg
                WHERE rg.status = 'PENDING' AND rg.deleted_at IS NULL""", params);

        String invoiceJoin = " FROM invoices i JOIN contracts c ON c.id=i.contract_id JOIN room_assignments ra ON ra.id=c.assignment_id "
                + "JOIN beds b ON b.id=ra.bed_id JOIN rooms r ON r.id=b.room_id ";
        String invoiceWhere = " WHERE i.deleted_at IS NULL AND i.billing_period >= :fromDate AND i.billing_period <= :toDate " + building("r", buildingId);
        Map<String, Object> invoice = one("SELECT "
                + "SUM(CASE WHEN i.status IN ('ISSUED','PARTIALLY_PAID','OVERDUE') THEN 1 ELSE 0 END) AS unpaid, "
                + "SUM(CASE WHEN i.status='OVERDUE' OR (i.due_date < :today AND i.status IN ('ISSUED','PARTIALLY_PAID')) THEN 1 ELSE 0 END) AS overdue, "
                + "SUM(CASE WHEN i.status IN ('ISSUED','PARTIALLY_PAID','OVERDUE') THEN i.total_amount-i.paid_amount ELSE 0 END) AS debt"
                + invoiceJoin + invoiceWhere, params);

        long openIncidents = scalarLong("""
                SELECT COUNT(*) FROM requests q
                WHERE q.status IN ('PENDING','PROCESSING') AND q.deleted_at IS NULL""", params);
        long violationCount = scalarLong(violationCountSql(buildingId), params);

        DashboardResponse.StaffKpi staff = new DashboardResponse.StaffKpi(
                residents, number(facility.get("total_rooms")), number(facility.get("available_rooms")),
                totalBeds, availableBeds, percent(residents, totalBeds), pendingRegistrations,
                number(invoice.get("unpaid")), number(invoice.get("overdue")), decimal(invoice.get("debt")),
                openIncidents, violationCount);

        DashboardResponse.AdminKpi admin = includeAdmin ? adminKpi(range, params) : null;
        return new DashboardResponse(range.from(), range.to(), buildingId, Instant.now(), staff, admin,
                buildingOccupancy(buildingId, params), monthlyFinance(buildingId, params),
                violationSummary(buildingId, params), includeAdmin ? auditSummary(params) : List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public ReportTableResponse report(ReportType type, LocalDate from, LocalDate to, UUID buildingId) {
        Range range = range(from, to);
        MapSqlParameterSource params = parameters(range, buildingId);
        List<ReportTableResponse.Column> columns = columns(type);
        String sql = switch (type) {
            case RESIDENTS -> residentsSql(buildingId);
            case CONTRACTS -> contractsSql(buildingId);
            case FINANCE -> financeSql(buildingId);
            case OPERATIONS -> operationsSql(buildingId);
        };
        List<Map<String, Object>> rows = jdbc.query(sql, params, (rs, rowNum) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            for (ReportTableResponse.Column column : columns) row.put(column.key(), normalize(rs.getObject(column.key())));
            return row;
        });
        return new ReportTableResponse(type, range.from(), range.to(), buildingId, columns, rows, rows.size());
    }

    @Override
    public byte[] exportCsv(ReportType type, LocalDate from, LocalDate to, UUID buildingId) {
        ReportTableResponse report = report(type, from, to, buildingId);
        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append(report.columns().stream().map(column -> csv(column.label())).reduce((a, b) -> a + "," + b).orElse(""));
        csv.append("\r\n");
        for (Map<String, Object> row : report.rows()) {
            csv.append(report.columns().stream().map(column -> csv(display(row.get(column.key()))))
                    .reduce((a, b) -> a + "," + b).orElse(""));
            csv.append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private DashboardResponse.AdminKpi adminKpi(Range range, MapSqlParameterSource params) {
        Map<String, Object> account = one("""
                SELECT COUNT(*) AS total_accounts,
                       SUM(CASE WHEN status='ACTIVE' THEN 1 ELSE 0 END) AS active_accounts,
                       SUM(CASE WHEN status='LOCKED' THEN 1 ELSE 0 END) AS locked_accounts,
                       SUM(CASE WHEN role='ADMIN' THEN 1 ELSE 0 END) AS admin_accounts,
                       SUM(CASE WHEN role='STAFF' THEN 1 ELSE 0 END) AS staff_accounts,
                       SUM(CASE WHEN role='USER' THEN 1 ELSE 0 END) AS student_accounts
                FROM users WHERE deleted_at IS NULL""", params);
        long audits = scalarLong("SELECT COUNT(*) FROM audit_logs WHERE CAST(created_at AS DATE) BETWEEN :fromDate AND :toDate", params);
        return new DashboardResponse.AdminKpi(number(account.get("total_accounts")), number(account.get("active_accounts")),
                number(account.get("locked_accounts")), number(account.get("admin_accounts")),
                number(account.get("staff_accounts")), number(account.get("student_accounts")), audits);
    }

    private List<DashboardResponse.BuildingOccupancy> buildingOccupancy(UUID buildingId, MapSqlParameterSource params) {
        String sql = """
                SELECT bu.id, bu.code, bu.name, COUNT(b.id) AS total_beds,
                       SUM(CASE WHEN b.status='OCCUPIED' THEN 1 ELSE 0 END) AS occupied_beds,
                       SUM(CASE WHEN b.status='AVAILABLE' THEN 1 ELSE 0 END) AS available_beds
                FROM buildings bu LEFT JOIN rooms r ON r.building_id=bu.id AND r.deleted_at IS NULL
                LEFT JOIN beds b ON b.room_id=r.id AND b.deleted_at IS NULL
                WHERE bu.deleted_at IS NULL""" + (buildingId == null ? "" : " AND bu.id=:buildingId")
                + " GROUP BY bu.id, bu.code, bu.name ORDER BY bu.code";
        return jdbc.query(sql, params, (rs, n) -> {
            long total = rs.getLong("total_beds"); long occupied = rs.getLong("occupied_beds");
            return new DashboardResponse.BuildingOccupancy(rs.getObject("id", UUID.class), rs.getString("code"),
                    rs.getString("name"), total, occupied, rs.getLong("available_beds"), percent(occupied, total));
        });
    }

    private List<DashboardResponse.MonthlyFinance> monthlyFinance(UUID buildingId, MapSqlParameterSource params) {
        String sql = """
                SELECT i.billing_period, i.total_amount, i.paid_amount
                FROM invoices i JOIN contracts c ON c.id=i.contract_id JOIN room_assignments ra ON ra.id=c.assignment_id
                JOIN beds b ON b.id=ra.bed_id JOIN rooms r ON r.id=b.room_id
                WHERE i.deleted_at IS NULL AND i.status <> 'CANCELLED'
                  AND i.billing_period >= :fromDate AND i.billing_period <= :toDate"""
                + building("r", buildingId) + " ORDER BY i.billing_period";
        Map<YearMonth, BigDecimal[]> grouped = new TreeMap<>();
        jdbc.query(sql, params, rs -> {
            YearMonth month = YearMonth.from(rs.getDate("billing_period").toLocalDate());
            BigDecimal[] values = grouped.computeIfAbsent(month, ignored -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            values[0] = values[0].add(rs.getBigDecimal("total_amount")); values[1] = values[1].add(rs.getBigDecimal("paid_amount"));
        });
        return grouped.entrySet().stream().map(entry -> new DashboardResponse.MonthlyFinance(entry.getKey().toString(),
                money(entry.getValue()[0]), money(entry.getValue()[1]), money(entry.getValue()[0].subtract(entry.getValue()[1])))).toList();
    }

    private List<DashboardResponse.StatusCount> violationSummary(UUID buildingId, MapSqlParameterSource params) {
        String sql = "SELECT v.violation_type AS item_key, COUNT(*) AS item_count FROM violations v "
                + "WHERE v.deleted_at IS NULL AND CAST(v.occurred_at AS DATE) BETWEEN :fromDate AND :toDate "
                + userBuildingExists("v.user_id", buildingId) + " GROUP BY v.violation_type ORDER BY item_count DESC";
        return statusCounts(sql, params);
    }

    private List<DashboardResponse.StatusCount> auditSummary(MapSqlParameterSource params) {
        return statusCounts("SELECT action AS item_key, COUNT(*) AS item_count FROM audit_logs "
                + "WHERE CAST(created_at AS DATE) BETWEEN :fromDate AND :toDate GROUP BY action ORDER BY item_count DESC", params);
    }

    private List<DashboardResponse.StatusCount> statusCounts(String sql, MapSqlParameterSource params) {
        return jdbc.query(sql, params, (rs, n) -> new DashboardResponse.StatusCount(rs.getString("item_key"),
                label(rs.getString("item_key")), rs.getLong("item_count")));
    }

    private String residentsSql(UUID buildingId) {
        return """
                SELECT COALESCE(up.student_code, u.username) AS student_code, COALESCE(up.full_name, u.username) AS full_name,
                       u.email, bu.code AS building_code, r.room_number, b.bed_number, ra.start_date
                FROM room_assignments ra JOIN users u ON u.id=ra.user_id LEFT JOIN user_profiles up ON up.user_id=u.id
                JOIN beds b ON b.id=ra.bed_id JOIN rooms r ON r.id=b.room_id JOIN buildings bu ON bu.id=r.building_id
                WHERE ra.status='ACTIVE' AND ra.deleted_at IS NULL""" + building("r", buildingId)
                + " ORDER BY bu.code, r.room_number, b.bed_number";
    }

    private String contractsSql(UUID buildingId) {
        return """
                SELECT c.contract_code, COALESCE(up.student_code,u.username) AS student_code,
                       COALESCE(up.full_name,u.username) AS full_name, bu.code AS building_code, r.room_number,
                       c.start_date, c.end_date, c.rental_price, c.deposit, c.status
                FROM contracts c JOIN users u ON u.id=c.user_id LEFT JOIN user_profiles up ON up.user_id=u.id
                JOIN room_assignments ra ON ra.id=c.assignment_id JOIN beds b ON b.id=ra.bed_id
                JOIN rooms r ON r.id=b.room_id JOIN buildings bu ON bu.id=r.building_id
                WHERE c.deleted_at IS NULL AND c.end_date >= :fromDate AND c.end_date <= :toDate"""
                + building("r", buildingId) + " ORDER BY c.end_date, c.contract_code";
    }

    private String financeSql(UUID buildingId) {
        return """
                SELECT i.invoice_code, COALESCE(up.student_code,u.username) AS student_code,
                       COALESCE(up.full_name,u.username) AS full_name, bu.code AS building_code, r.room_number,
                       i.billing_period, i.due_date, i.total_amount, i.paid_amount,
                       (i.total_amount-i.paid_amount) AS remaining_amount, i.status
                FROM invoices i JOIN users u ON u.id=i.user_id LEFT JOIN user_profiles up ON up.user_id=u.id
                JOIN contracts c ON c.id=i.contract_id JOIN room_assignments ra ON ra.id=c.assignment_id
                JOIN beds b ON b.id=ra.bed_id JOIN rooms r ON r.id=b.room_id JOIN buildings bu ON bu.id=r.building_id
                WHERE i.deleted_at IS NULL AND i.billing_period >= :fromDate AND i.billing_period <= :toDate"""
                + building("r", buildingId) + " ORDER BY i.billing_period DESC, i.invoice_code";
    }

    private String operationsSql(UUID buildingId) {
        String buildingCondition = userBuildingExists("source.user_id", buildingId);
        return """
                SELECT source.operation_type, source.reference_code, COALESCE(up.student_code,u.username) AS student_code,
                       COALESCE(up.full_name,u.username) AS full_name, source.status, source.created_at, source.description
                FROM (
                    SELECT 'REQUEST' AS operation_type, q.request_code AS reference_code, q.user_id,
                           CAST(q.status AS VARCHAR) AS status, q.created_at, q.title AS description
                    FROM requests q WHERE q.deleted_at IS NULL
                    UNION ALL
                    SELECT 'TRANSFER', t.request_code, t.user_id, CAST(t.status AS VARCHAR), t.created_at, t.reason
                    FROM transfer_requests t WHERE t.deleted_at IS NULL
                    UNION ALL
                    SELECT 'RETURN', rr.request_code, rr.user_id, CAST(rr.status AS VARCHAR), rr.created_at, rr.reason
                    FROM return_requests rr WHERE rr.deleted_at IS NULL
                    UNION ALL
                    SELECT 'VIOLATION', v.violation_code, v.user_id, CAST(v.status AS VARCHAR), v.created_at, v.description
                    FROM violations v WHERE v.deleted_at IS NULL
                ) source JOIN users u ON u.id=source.user_id LEFT JOIN user_profiles up ON up.user_id=u.id
                WHERE CAST(source.created_at AS DATE) BETWEEN :fromDate AND :toDate""" + buildingCondition
                + " ORDER BY source.created_at DESC";
    }

    private List<ReportTableResponse.Column> columns(ReportType type) {
        return switch (type) {
            case RESIDENTS -> List.of(col("student_code","Mã sinh viên"),col("full_name","Họ và tên"),col("email","Email"),col("building_code","Tòa"),col("room_number","Phòng"),col("bed_number","Giường"),col("start_date","Ngày vào ở"));
            case CONTRACTS -> List.of(col("contract_code","Mã hợp đồng"),col("student_code","Mã sinh viên"),col("full_name","Họ và tên"),col("building_code","Tòa"),col("room_number","Phòng"),col("start_date","Ngày bắt đầu"),col("end_date","Ngày kết thúc"),col("rental_price","Giá phòng"),col("deposit","Tiền cọc"),col("status","Trạng thái"));
            case FINANCE -> List.of(col("invoice_code","Mã hóa đơn"),col("student_code","Mã sinh viên"),col("full_name","Họ và tên"),col("building_code","Tòa"),col("room_number","Phòng"),col("billing_period","Kỳ hóa đơn"),col("due_date","Hạn thanh toán"),col("total_amount","Tổng tiền"),col("paid_amount","Đã thanh toán"),col("remaining_amount","Còn phải thu"),col("status","Trạng thái"));
            case OPERATIONS -> List.of(col("operation_type","Nghiệp vụ"),col("reference_code","Mã tham chiếu"),col("student_code","Mã sinh viên"),col("full_name","Họ và tên"),col("status","Trạng thái"),col("created_at","Thời gian"),col("description","Nội dung"));
        };
    }

    private String violationCountSql(UUID buildingId) {
        return "SELECT COUNT(*) FROM violations v WHERE v.deleted_at IS NULL AND CAST(v.occurred_at AS DATE) BETWEEN :fromDate AND :toDate "
                + userBuildingExists("v.user_id", buildingId);
    }
    private String userBuildingExists(String userColumn, UUID buildingId) {
        return buildingId == null ? "" : " AND EXISTS (SELECT 1 FROM room_assignments ax JOIN beds bx ON bx.id=ax.bed_id "
                + "JOIN rooms rx ON rx.id=bx.room_id WHERE ax.user_id=" + userColumn
                + " AND ax.status='ACTIVE' AND ax.deleted_at IS NULL AND rx.building_id=:buildingId)";
    }
    private String building(String roomAlias, UUID buildingId) { return buildingId == null ? "" : " AND " + roomAlias + ".building_id=:buildingId"; }
    private MapSqlParameterSource parameters(Range range, UUID buildingId) {
        return new MapSqlParameterSource().addValue("fromDate", Date.valueOf(range.from())).addValue("toDate", Date.valueOf(range.to()))
                .addValue("fromTime", Timestamp.valueOf(range.from().atStartOfDay()))
                .addValue("toTime", Timestamp.valueOf(range.to().plusDays(1).atStartOfDay()))
                .addValue("today", Date.valueOf(LocalDate.now(REPORT_ZONE))).addValue("buildingId", buildingId);
    }
    private Range range(LocalDate from, LocalDate to) {
        LocalDate resolvedTo = to == null ? LocalDate.now(REPORT_ZONE) : to;
        LocalDate resolvedFrom = from == null ? resolvedTo.minusMonths(5).withDayOfMonth(1) : from;
        if (resolvedFrom.isAfter(resolvedTo) || resolvedFrom.plusYears(MAX_RANGE_YEARS).isBefore(resolvedTo))
            throw new BusinessException(ErrorCode.INVALID_REPORT_RANGE);
        return new Range(resolvedFrom, resolvedTo);
    }
    private Map<String,Object> one(String sql, MapSqlParameterSource params) { return jdbc.queryForMap(sql, params); }
    private long scalarLong(String sql, MapSqlParameterSource params) { Number value=jdbc.queryForObject(sql,params,Number.class); return value==null?0:value.longValue(); }
    private long number(Object value) { return value instanceof Number n ? n.longValue() : 0; }
    private BigDecimal decimal(Object value) { return value instanceof BigDecimal b ? money(b) : value instanceof Number n ? money(BigDecimal.valueOf(n.doubleValue())) : BigDecimal.ZERO.setScale(2); }
    private BigDecimal percent(long part,long total) { return total==0?BigDecimal.ZERO.setScale(1):BigDecimal.valueOf(part*100.0/total).setScale(1,RoundingMode.HALF_UP); }
    private BigDecimal money(BigDecimal value) { return value.setScale(2,RoundingMode.HALF_UP); }
    private ReportTableResponse.Column col(String key,String label){return new ReportTableResponse.Column(key,label);}
    private Object normalize(Object value) { if(value instanceof Date d)return d.toLocalDate().toString(); if(value instanceof Timestamp t)return t.toInstant().toString(); return value; }
    private String display(Object value){return value==null?"":String.valueOf(value);}
    private String csv(String value){return "\""+value.replace("\"","\"\"").replace("\r"," ").replace("\n"," ")+"\"";}
    private String label(String key) {
        return switch (key) {
            case "DISCIPLINE" -> "Vi phạm nội quy";
            case "PROPERTY_DAMAGE" -> "Hư hỏng tài sản";
            case "SAFETY" -> "An toàn";
            case "NOISE" -> "Tiếng ồn";
            case "OTHER" -> "Khác";
            case "LOGIN" -> "Đăng nhập";
            case "LOGOUT" -> "Đăng xuất";
            case "REGISTER" -> "Đăng ký tài khoản";
            case "IMPORT_STUDENT_REGISTRY" -> "Nhập danh sách sinh viên";
            case "UPDATE_STUDENT_REGISTRY" -> "Cập nhật hồ sơ sinh viên";
            case "ACTIVATE_STUDENT" -> "Kích hoạt sinh viên";
            case "DEACTIVATE_STUDENT" -> "Tạm ngưng sinh viên";
            case "CREATE_REGISTRATION" -> "Tạo hồ sơ nội trú";
            case "CANCEL_REGISTRATION" -> "Hủy hồ sơ nội trú";
            case "APPROVE_REGISTRATION" -> "Duyệt hồ sơ nội trú";
            case "REJECT_REGISTRATION" -> "Từ chối hồ sơ nội trú";
            case "CREATE_ASSIGNMENT" -> "Phân giường";
            case "END_ASSIGNMENT" -> "Kết thúc phân giường";
            case "CREATE_CONTRACT" -> "Tạo hợp đồng";
            case "ACTIVATE_CONTRACT" -> "Kích hoạt hợp đồng";
            case "RENEW_CONTRACT" -> "Gia hạn hợp đồng";
            case "TERMINATE_CONTRACT" -> "Thanh lý hợp đồng";
            case "EXPIRE_CONTRACT" -> "Hợp đồng hết hạn";
            case "CREATE_METER" -> "Thêm công tơ";
            case "RECORD_METER_READING" -> "Ghi chỉ số công tơ";
            case "CREATE_TARIFF" -> "Thêm đơn giá";
            case "ISSUE_INVOICE" -> "Phát hành hóa đơn";
            case "RECORD_PAYMENT" -> "Ghi nhận thanh toán";
            case "CREATE_SUPPORT_REQUEST" -> "Tạo yêu cầu hỗ trợ";
            case "PROCESS_SUPPORT_REQUEST" -> "Xử lý yêu cầu hỗ trợ";
            case "REOPEN_SUPPORT_REQUEST" -> "Mở lại yêu cầu hỗ trợ";
            case "ADD_REQUEST_ATTACHMENT" -> "Thêm tệp yêu cầu";
            case "CREATE_TRANSFER_REQUEST" -> "Tạo đơn chuyển phòng";
            case "APPROVE_TRANSFER" -> "Duyệt chuyển phòng";
            case "REJECT_TRANSFER" -> "Từ chối chuyển phòng";
            case "CREATE_RETURN_REQUEST" -> "Tạo đơn trả phòng";
            case "PROCESS_RETURN" -> "Xử lý trả phòng";
            case "COMPLETE_RETURN" -> "Hoàn tất trả phòng";
            case "REJECT_RETURN" -> "Từ chối trả phòng";
            case "CREATE_VIOLATION" -> "Lập biên bản vi phạm";
            case "APPEAL_VIOLATION" -> "Khiếu nại vi phạm";
            case "RESOLVE_VIOLATION" -> "Xử lý vi phạm";
            case "MARK_NOTIFICATION_READ" -> "Đọc thông báo";
            default -> key.replace('_', ' ');
        };
    }
    private record Range(LocalDate from, LocalDate to) {}
}
