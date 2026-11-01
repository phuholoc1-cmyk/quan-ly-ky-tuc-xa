# Phase 8 — Hardening, UAT và Release

Tài liệu này là cổng kiểm soát trước khi bàn giao hệ thống KTX. Một mục chỉ được coi là hoàn thành khi có bằng chứng (kết quả test, biên bản UAT hoặc log diễn tập), không chỉ vì chức năng đã được code.

## Phạm vi đã triển khai

- Trang **Nhật ký hệ thống** dành riêng cho ADMIN, có tìm kiếm, lọc thời gian/hành động, phân trang và xuất CSV.
- Audit Log lưu người thao tác, hành động, đối tượng, IP và User-Agent; API không trả `old_value/new_value` để hạn chế lộ dữ liệu nghiệp vụ.
- CORS/WebSocket dùng danh sách origin cấu hình, không chấp nhận wildcard khi bật credentials.
- JWT kiểm tra secret tối thiểu 32 byte; access token và refresh token đều có hạn sử dụng, refresh token được kiểm tra chữ ký trước khi tra session.
- Token blacklist chỉ lưu SHA-256 của token; rate limit và blacklist có fallback cục bộ khi Redis tạm mất kết nối.
- Security headers, health check và Prometheus endpoint đã được cấu hình.
- Route frontend lazy-load; trang quản trị không tải toàn bộ màn hình ngay khi mở ứng dụng.
- Test bổ sung cho Audit Log, JWT, authorization và Redis fallback.

## Tài liệu bàn giao

- [Rà soát bảo mật](SECURITY_REVIEW.md)
- [Checklist UAT](UAT_CHECKLIST.md)
- [Runbook release, backup và rollback](RELEASE_RUNBOOK.md)
- [Báo cáo kiểm thử](TEST_REPORT.md)

## Việc cần môi trường thật hoặc xác nhận bên ngoài

- Quét CVE dependency trong pipeline có truy cập Internet.
- Chạy load test với PostgreSQL/Redis tương đương production.
- Chạy Flyway trên PostgreSQL sạch và bản sao database gần production.
- Diễn tập backup/restore, deploy/rollback và lưu log bằng chứng.
- UAT đủ ba vai trò và chữ ký chấp thuận của người hướng dẫn/người dùng đại diện.

Các mục này cố ý để trạng thái chưa hoàn thành trong checklist tổng cho tới khi có bằng chứng.
