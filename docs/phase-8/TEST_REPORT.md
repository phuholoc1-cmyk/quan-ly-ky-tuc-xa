# Báo cáo kiểm thử Phase 8

## Lệnh kiểm tra chuẩn

Backend:

```powershell
cd Base_java_spring_boot
.\gradlew clean test
```

Frontend:

```powershell
cd Fe
npm run typecheck
npm run lint:ui
npm run lint:a11y
npm run build
```

## Phạm vi tự động

- Transaction/concurrency: phân giường và thanh toán đồng thời, rollback khi lỗi.
- Contract: tạo, kích hoạt, gia hạn, thanh lý và điều kiện nhất quán.
- Authorization: USER/STAFF/ADMIN trên các luồng chính và Audit Log.
- Audit Log: metadata request, tìm kiếm, lọc thời gian, CSV BOM, giới hạn khoảng ngày.
- JWT: chữ ký, expiration, refresh session ID và độ dài secret.
- Reliability: cache, rate limiter và token blacklist khi Redis lỗi.
- Frontend: TypeScript/build, cấm native interactive ngoài base components, kiểm tra alt/rel tĩnh.

## Kết quả lần cuối

Điền sau khi chạy verification cuối:

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| Backend tests | Đạt: 60/60, 0 failure, 0 error | `Base_java_spring_boot/build/reports/tests/test/index.html` |
| Frontend typecheck/build | Đạt | Vite production build ngày 14/10/2026 |
| UI native guard | Đạt | `npm run lint:ui` |
| Accessibility static guard | Đạt | `npm run lint:a11y` |
| PostgreSQL Flyway sạch | Chưa diễn tập | Log Flyway |
| Backup/restore | Chưa diễn tập | Dump checksum + restore log |
| UAT | Chưa ký | Biên bản UAT |

Kiểm thử tự động không thay thế UAT, kiểm thử thiết bị thật, load test hoặc diễn tập vận hành.
