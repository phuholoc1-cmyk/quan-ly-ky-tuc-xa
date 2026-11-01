# Rà soát bảo mật Phase 8

## Authentication và token

- Access token có expiration theo `JWT_ACCESS_EXPIRATION` (giây).
- Refresh token có expiration theo `JWT_REFRESH_EXPIRATION` (ví dụ `7d`) và được xác thực chữ ký/hạn dùng.
- JWT secret phải dài tối thiểu 32 byte. Production phải dùng secret ngẫu nhiên riêng, không dùng giá trị mẫu.
- Logout lưu hash SHA-256 của access token vào blacklist thay vì lưu raw token.
- Redis lỗi: blacklist và rate limiter vẫn bảo vệ trong phạm vi từng instance. Khi chạy nhiều instance, Redis phải có cảnh báo và được phục hồi sớm vì fallback cục bộ không chia sẻ trạng thái.

## Authorization

- Route `/audit-logs` yêu cầu `ROLE_ADMIN` ở cả backend và frontend.
- API quản lý sử dụng `@PreAuthorize`; API sinh viên chỉ cho vai trò USER và service phải kiểm tra ownership theo user hiện tại.
- Test `PhaseFlowAuthorizationTest` khóa các luồng quản lý/sinh viên chính. Khi thêm controller mới phải cập nhật test này.

## CORS, CSRF và headers

- `APP_ALLOWED_ORIGINS` là danh sách origin phân cách bằng dấu phẩy; không dùng `*`.
- API dùng JWT bearer, không dùng session cookie nên CSRF được tắt có chủ đích.
- Header: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, giới hạn camera/microphone/geolocation.

## Upload và dữ liệu nhạy cảm

- File ảnh/phụ lục phải kiểm tra MIME, phần mở rộng, kích thước và đường dẫn sau normalize.
- Không log password, JWT, SMTP password, VNPay secret hoặc Gemini API key.
- API Audit Log không xuất snapshot `old_value/new_value`; chỉ ADMIN xem metadata cần thiết.
- `.env` không commit. Các credential từng gửi qua chat/screenshot phải được **thu hồi và tạo lại** trước khi deploy.

## Việc còn phải thực hiện trước production

- [ ] Chạy dependency vulnerability scan và xử lý mức Critical/High.
- [ ] Kiểm thử xâm nhập cơ bản: IDOR, upload giả MIME, brute force, JWT tamper, CORS origin lạ.
- [ ] Bật TLS tại reverse proxy và chỉ forward `X-Forwarded-For` từ proxy tin cậy.
- [ ] Cấu hình alert Redis/PostgreSQL/API error rate.
- [ ] Rà soát phân quyền WebSocket nếu bổ sung topic chứa dữ liệu riêng tư.
