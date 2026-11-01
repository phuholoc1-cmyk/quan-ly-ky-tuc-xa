# Runbook release, backup và rollback

## 1. Điều kiện trước release

- Tất cả backend test, frontend typecheck/build, UI guard và accessibility guard đều pass.
- Không commit `.env`, dump database, khóa API hoặc file upload của người dùng.
- Chốt maintenance window, người thực hiện và người duyệt rollback.
- Ghi lại commit/tag, version image, Flyway version hiện tại và checksum artifact.

## 2. Backup PostgreSQL

Chạy từ máy có `pg_dump` và biến môi trường kết nối phù hợp:

```powershell
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
pg_dump --host="$env:PGHOST" --port="$env:PGPORT" --dbname="$env:PGDATABASE" --username="$env:PGUSER" --format=custom --file="ktx-$stamp.dump"
Get-FileHash "ktx-$stamp.dump" -Algorithm SHA256
```

Lưu file dump và checksum ở kho backup được mã hóa, ngoài máy ứng dụng. Không đưa password vào command history; dùng `.pgpass`/secret manager.

## 3. Diễn tập restore

Chỉ restore vào database thử nghiệm trống, tuyệt đối không chạy nhầm production:

```powershell
createdb --host=localhost --username=postgres ktx_restore_test
pg_restore --exit-on-error --clean --if-exists --no-owner --dbname=ktx_restore_test .\ktx-YYYYMMDD-HHMMSS.dump
```

Sau restore: chạy kiểm tra số lượng users, rooms, assignments, contracts, invoices, payments và audit_logs; đăng nhập smoke test bằng tài khoản test. Lưu log và thời gian RTO/RPO thực tế.

## 4. Deploy

1. Đưa hệ thống về chế độ bảo trì nếu migration ảnh hưởng bảng lớn.
2. Backup và xác nhận checksum.
3. Nạp secret qua môi trường/secret manager; không bake secret vào image.
4. Khởi động PostgreSQL/Redis, kiểm tra kết nối.
5. Deploy backend; Flyway phải hoàn thành tới migration mới nhất trước khi nhận traffic.
6. Kiểm tra `/api/v1/actuator/health`, log error và metric Prometheus.
7. Deploy frontend cùng `VITE_API_BASE_URL` đúng môi trường.
8. Smoke test: login ba vai trò, danh sách phòng, phân phòng, hợp đồng, hóa đơn, Audit Log.
9. Mở traffic và theo dõi error rate/latency tối thiểu 30 phút.

## 5. Rollback

- Rollback code/frontend về image/tag trước đó khi lỗi chỉ thuộc ứng dụng và schema còn tương thích.
- Flyway migration không sửa ngược thủ công trong production. Nếu schema/data bị hỏng, dừng ghi, cô lập hệ thống, restore dump đã kiểm tra và deploy version tương ứng.
- Thu hồi token/secret nếu sự cố liên quan bảo mật.
- Ghi incident: thời gian, ảnh hưởng, nguyên nhân, quyết định rollback và bước phòng ngừa.

## 6. Bằng chứng cần lưu

- [ ] Log test/build và mã commit.
- [ ] Flyway info trước/sau deploy.
- [ ] Tên file backup, SHA-256, vị trí lưu và kết quả restore rehearsal.
- [ ] Kết quả health/smoke test.
- [ ] Biên bản UAT và người duyệt release.
- [ ] Kết quả theo dõi sau release.
