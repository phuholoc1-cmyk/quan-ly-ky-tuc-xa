# Checklist UAT hệ thống quản lý KTX

Ghi người thực hiện, ngày kiểm thử, môi trường, mã build và bằng chứng (ảnh/video/log) cho từng ca. Không đánh dấu đạt nếu chỉ kiểm tra giao diện mà chưa xác nhận dữ liệu PostgreSQL.

## Thông tin phiên UAT

- Môi trường: ........................................................
- Mã build/commit: ...................................................
- Ngày kiểm thử: .....................................................
- Người xác nhận: ....................................................

## USER — Sinh viên

- [ ] Đăng ký, xác minh email, đăng nhập và đổi mật khẩu.
- [ ] Gửi/hủy hồ sơ đăng ký phòng đúng giới tính và loại phòng.
- [ ] Xem đúng giường, phòng và hợp đồng của chính mình; không xem được dữ liệu sinh viên khác.
- [ ] Xem hóa đơn, preview chi tiết, lọc lịch sử và thanh toán VNPay sandbox.
- [ ] Gửi yêu cầu hỗ trợ có tệp đính kèm hợp lệ.
- [ ] Gửi đơn chuyển phòng, trả phòng và khiếu nại vi phạm.
- [ ] Xem/đánh dấu thông báo đã đọc.
- [ ] Giao diện dùng được trên điện thoại, máy tính bảng và laptop.

## STAFF — Nhân viên

- [ ] Duyệt/từ chối hồ sơ và phân đúng phòng/giường còn trống.
- [ ] Hai nhân viên cùng chọn một giường: chỉ một thao tác thành công.
- [ ] Tạo, kích hoạt, gia hạn và thanh lý hợp đồng.
- [ ] Quản lý tòa/tầng/phòng/giường, ảnh phòng và bảng giá.
- [ ] Nhập chỉ số, đơn giá, preview rồi phát hành hóa đơn.
- [ ] Ghi nhận thanh toán trực tiếp; retry không tạo giao dịch trùng.
- [ ] Xử lý hỗ trợ, chuyển phòng, trả phòng và vi phạm.
- [ ] Không truy cập được trang Nhật ký hệ thống dành cho ADMIN.

## ADMIN — Quản trị viên

- [ ] Thực hiện được toàn bộ nghiệp vụ STAFF.
- [ ] Quản lý tài khoản/role đúng phạm vi.
- [ ] Xem dashboard và xuất báo cáo đúng bộ lọc.
- [ ] Xem, lọc, phân trang và xuất CSV Nhật ký hệ thống.
- [ ] Audit hiển thị đúng tài khoản, hành động, thời gian, IP; không lộ secret/token.
- [ ] Kiểm tra health/metrics theo chính sách truy cập vận hành.

## Chấp thuận

- [ ] Không còn lỗi blocker/critical.
- [ ] Các lỗi Major/Minor đã có người phụ trách và hạn xử lý.
- [ ] Người dùng đại diện chấp thuận UAT.
- [ ] Giáo viên hướng dẫn/chủ nhiệm đề tài xác nhận phạm vi bàn giao.

Kết luận: `ĐẠT / KHÔNG ĐẠT`  
Người ký: ................................ Ngày: ........................
