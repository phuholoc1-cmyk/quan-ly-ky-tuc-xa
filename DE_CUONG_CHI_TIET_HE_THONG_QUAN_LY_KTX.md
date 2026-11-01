# ĐỀ CƯƠNG CHI TIẾT ĐỒ ÁN

## XÂY DỰNG HỆ THỐNG QUẢN LÝ KÝ TÚC XÁ SINH VIÊN TRÊN NỀN TẢNG WEB

> **Tình trạng tài liệu:** Bản đề cương cập nhật theo tiến độ dự án đến ngày 13/10/2026  
> **Tiến độ kỹ thuật hiện tại:** Hoàn thành Phase 0–7; Phase 8 (Hardening, UAT và Release) chưa thực hiện  
> **Mục đích sử dụng:** Chuyển sang Word để gửi giảng viên hướng dẫn xem xét và góp ý

---

## THÔNG TIN CHUNG

| Nội dung | Thông tin |
|---|---|
| Tên đề tài tiếng Việt | Xây dựng hệ thống quản lý ký túc xá sinh viên trên nền tảng web |
| Tên đề tài tiếng Anh | Development of a Web-based Student Dormitory Management System |
| Sinh viên thực hiện | [Điền họ và tên] |
| Mã sinh viên | [Điền mã sinh viên] |
| Lớp / Khóa | [Điền lớp và khóa] |
| Ngành / Chuyên ngành | [Điền ngành hoặc chuyên ngành] |
| Giảng viên hướng dẫn | [Điền họ tên giảng viên] |
| Đơn vị đào tạo | [Điền khoa và trường] |
| Thời gian thực hiện | [Điền thời gian chính thức theo kế hoạch của nhà trường] |
| Loại sản phẩm | Hệ thống phần mềm quản lý ký túc xá dạng ứng dụng web |

---

# 1. TÊN ĐỀ TÀI

**Xây dựng hệ thống quản lý ký túc xá sinh viên trên nền tảng web.**

Tên rút gọn sử dụng trong tài liệu: **Hệ thống quản lý KTX**.

---

# 2. LÝ DO CHỌN ĐỀ TÀI

Ký túc xá là một bộ phận quan trọng trong hoạt động hỗ trợ sinh viên của các trường đại học. Quá trình vận hành ký túc xá thường bao gồm nhiều nghiệp vụ có quan hệ chặt chẽ với nhau như tiếp nhận hồ sơ đăng ký, xét duyệt, phân phòng và giường, quản lý hợp đồng, ghi chỉ số điện nước, phát hành hóa đơn, thanh toán, xử lý yêu cầu, chuyển phòng, trả phòng và theo dõi vi phạm.

Nếu các nghiệp vụ trên được quản lý bằng bảng tính hoặc nhiều phần mềm rời rạc thì dễ xuất hiện các vấn đề:

- Thông tin sinh viên, phòng, giường và hợp đồng không đồng bộ.
- Có nguy cơ phân cùng một giường cho nhiều sinh viên khi nhiều nhân viên thao tác đồng thời.
- Khó theo dõi lịch sử thay đổi phòng, hợp đồng, hóa đơn và thanh toán.
- Việc tính tiền phòng, điện, nước và phân bổ chi phí dễ sai sót.
- Sinh viên không chủ động theo dõi hồ sơ, công nợ và trạng thái yêu cầu.
- Nhân viên mất nhiều thời gian tổng hợp báo cáo và đối soát dữ liệu.
- Khó kiểm soát quyền truy cập và truy vết người thực hiện thao tác.

Vì vậy, đề tài hướng đến xây dựng một hệ thống quản lý tập trung, số hóa toàn bộ vòng đời nội trú và bảo đảm tính nhất quán dữ liệu. Hệ thống không chỉ cung cấp các chức năng quản lý cơ bản mà còn chú trọng phân quyền, transaction, xử lý đồng thời, lịch sử nghiệp vụ, thông báo và báo cáo vận hành.

Đề tài có tính thực tiễn cao, phù hợp để áp dụng kiến thức về phân tích nghiệp vụ, thiết kế cơ sở dữ liệu, lập trình web, bảo mật, kiểm thử phần mềm và triển khai hệ thống.

---

# 3. BÀI TOÁN ĐẶT RA

Hệ thống cần giải quyết bài toán quản lý thống nhất các nhóm dữ liệu và quy trình sau:

1. Quản lý tài khoản, hồ sơ người dùng và phân quyền.
2. Quản lý tòa nhà, tầng, phòng, giường và hình ảnh phòng.
3. Tiếp nhận danh sách sinh viên từ nhà trường và hỗ trợ sinh viên đăng ký tài khoản.
4. Tiếp nhận, xét duyệt hồ sơ đăng ký nội trú và phân giường.
5. Quản lý vòng đời hợp đồng nội trú.
6. Quản lý công tơ, chỉ số điện nước và đơn giá theo thời gian hiệu lực.
7. Lập hóa đơn, theo dõi công nợ và hỗ trợ thanh toán trực tiếp hoặc VNPay Sandbox.
8. Xử lý yêu cầu hỗ trợ, sự cố, chuyển phòng, trả phòng và vi phạm.
9. Gửi thông báo trong hệ thống, WebSocket và email cho các sự kiện quan trọng.
10. Cung cấp dashboard, báo cáo và xuất dữ liệu phục vụ quản lý.

Các quy trình phải được kiểm soát bằng trạng thái nghiệp vụ, quyền truy cập và ràng buộc dữ liệu, thay vì chỉ dừng ở các thao tác thêm, sửa, xóa đơn giản.

---

# 4. MỤC TIÊU ĐỀ TÀI

## 4.1. Mục tiêu tổng quát

Xây dựng một hệ thống web quản lý ký túc xá tập trung, hỗ trợ đầy đủ nghiệp vụ của sinh viên, nhân viên vận hành và quản trị viên; đồng thời bảo đảm an toàn truy cập, tính toàn vẹn dữ liệu, khả năng truy vết và trải nghiệm sử dụng trên nhiều loại thiết bị.

## 4.2. Mục tiêu cụ thể

- Xây dựng cơ chế đăng ký, xác thực email, đăng nhập và quản lý phiên bằng JWT.
- Thiết kế mô hình RBAC cho ba vai trò `USER`, `STAFF` và `ADMIN`.
- Quản lý cấu trúc KTX theo mô hình Tòa nhà → Tầng → Phòng → Giường.
- Hỗ trợ loại phòng 4, 6 và 8 người; kiểm tra giới tính và sức chứa phòng.
- Số hóa luồng đăng ký nội trú, duyệt hồ sơ và phân giường.
- Chống phân trùng giường khi hai nhân viên thao tác đồng thời.
- Quản lý tạo, kích hoạt, gia hạn và thanh lý hợp đồng.
- Quản lý điện, nước, bảng giá và tính phí theo số ngày cư trú.
- Hỗ trợ xem trước hóa đơn trước khi phát hành.
- Hỗ trợ thanh toán trực tiếp và cổng thanh toán VNPay Sandbox.
- Bảo đảm thanh toán idempotent, không thu vượt và không ghi nhận trùng.
- Cho phép sinh viên xem đầy đủ lịch sử hóa đơn và thanh toán của mình.
- Hỗ trợ gửi và xử lý yêu cầu, sự cố, chuyển phòng và trả phòng.
- Quản lý biên bản vi phạm và liên kết khoản phạt với hóa đơn.
- Cung cấp thông báo thời gian thực và email cho sự kiện quan trọng.
- Cung cấp dashboard STAFF/ADMIN, báo cáo theo thời gian và tòa nhà.
- Hỗ trợ xuất báo cáo CSV và Excel.
- Thiết kế giao diện responsive cho điện thoại, máy tính bảng và máy tính.
- Kiểm thử các quy tắc quan trọng về transaction, concurrency, permission và ownership.

---

# 5. CÂU HỎI NGHIÊN CỨU VÀ VẤN ĐỀ CẦN GIẢI QUYẾT

Đề tài tập trung trả lời các câu hỏi chính:

1. Làm thế nào để mô hình hóa đầy đủ vòng đời nội trú từ đăng ký đến trả phòng?
2. Làm thế nào để bảo đảm một giường không được phân cho hai sinh viên khi có thao tác đồng thời?
3. Làm thế nào để tính và phân bổ tiền phòng, điện, nước chính xác theo thời gian cư trú?
4. Làm thế nào để ngăn thanh toán trùng, thanh toán vượt số tiền còn nợ và sai lệch trạng thái hóa đơn?
5. Làm thế nào để mỗi vai trò chỉ xem và thao tác đúng dữ liệu thuộc phạm vi cho phép?
6. Làm thế nào để Redis tăng tốc truy vấn nhưng không trở thành nguồn dữ liệu nghiệp vụ chính?
7. Làm thế nào để giao diện nhiều chức năng vẫn nhất quán, dễ sử dụng và đáp ứng nhiều kích thước màn hình?

---

# 6. ĐỐI TƯỢNG VÀ PHẠM VI NGHIÊN CỨU

## 6.1. Đối tượng nghiên cứu

- Quy trình quản lý sinh viên nội trú tại ký túc xá.
- Mô hình phân quyền người dùng trong hệ thống web.
- Quản lý tài nguyên phòng và giường có xử lý đồng thời.
- Quản lý hợp đồng, hóa đơn, công nợ và thanh toán.
- Kiến trúc ứng dụng web Spring Boot và Vue.js.
- Quản lý dữ liệu quan hệ bằng PostgreSQL và cache bằng Redis.
- Kiểm thử nghiệp vụ, transaction, concurrency và authorization.

## 6.2. Phạm vi chức năng

Hệ thống gồm các phân hệ:

- Xác thực và quản lý tài khoản.
- Hồ sơ sinh viên và nhập/xuất danh sách.
- Cơ sở vật chất KTX.
- Đăng ký nội trú và phân phòng.
- Hợp đồng nội trú.
- Điện, nước, đơn giá và hóa đơn.
- Thanh toán trực tiếp và VNPay Sandbox.
- Yêu cầu hỗ trợ và báo sự cố.
- Chuyển phòng và trả phòng.
- Quản lý vi phạm.
- Thông báo và email.
- Dashboard và báo cáo.
- Audit log.

## 6.3. Phạm vi người dùng

| Vai trò | Phạm vi chính |
|---|---|
| Sinh viên (`USER`) | Quản lý hồ sơ cá nhân; đăng ký KTX; xem phòng, hợp đồng, hóa đơn, thanh toán, vi phạm và thông báo của mình; gửi yêu cầu chuyển/trả phòng hoặc báo sự cố |
| Nhân viên (`STAFF`) | Quản lý nghiệp vụ KTX: sinh viên, phòng/giường, đăng ký, phân phòng, hợp đồng, điện nước, hóa đơn, thanh toán, yêu cầu, chuyển/trả phòng, vi phạm và báo cáo vận hành |
| Quản trị viên (`ADMIN`) | Quản lý tài khoản, trạng thái tài khoản, vai trò/quyền, cấu hình hệ thống, audit và dashboard quản trị |

## 6.4. Phạm vi dữ liệu và nền tảng

- Dữ liệu nghiệp vụ chính lưu trong PostgreSQL.
- Redis chỉ dùng làm cache và hỗ trợ hiệu năng, không giữ invariant nghiệp vụ.
- Ảnh phòng và tệp đính kèm trong bản MVP lưu local thông qua lớp trừu tượng lưu trữ.
- Thời gian lưu theo UTC; giao diện báo cáo theo múi giờ `Asia/Bangkok`.
- Đơn vị tiền tệ là VND; dữ liệu tiền dùng kiểu số thập phân chính xác.
- Hệ thống chạy trên trình duyệt hiện đại và responsive từ màn hình rộng 360 px.

## 6.5. Các nội dung chưa thuộc phạm vi MVP

- Hoàn tiền tự động qua cổng thanh toán.
- Tính giá điện nước theo biểu giá lũy tiến phức tạp.
- Lưu trữ production bằng MinIO/S3.
- Xuất báo cáo PDF; phiên bản hiện tại hỗ trợ CSV và Excel.
- Phân quyền nhân viên riêng theo từng tòa nhà do mô hình dữ liệu hiện tại chưa có bảng gán nhân viên–tòa nhà.
- Triển khai production đa vùng hoặc kiến trúc microservice.

---

# 7. PHƯƠNG PHÁP THỰC HIỆN

## 7.1. Phương pháp khảo sát và phân tích

- Khảo sát quy trình thực tế của quản lý ký túc xá.
- Phân tích tác nhân, use case, trạng thái và các quy tắc nghiệp vụ.
- Xác định dữ liệu đầu vào, đầu ra và ràng buộc của từng quy trình.
- Xây dựng tài liệu BA làm nguồn yêu cầu thống nhất.
- Phân rã hệ thống theo các phân hệ có quan hệ nghiệp vụ rõ ràng.

## 7.2. Phương pháp thiết kế

- Thiết kế theo kiến trúc modular monolith.
- Thiết kế cơ sở dữ liệu quan hệ và quản lý phiên bản schema bằng Flyway.
- Sử dụng REST API, DTO và phân lớp Controller–Service–Repository.
- Thiết kế state transition cho các entity có vòng đời nghiệp vụ.
- Thiết kế RBAC kết hợp kiểm tra ownership.
- Xây dựng design system và các component giao diện dùng lại.

## 7.3. Phương pháp phát triển

- Phát triển theo từng phase từ nền tảng đến nghiệp vụ phức tạp.
- Ưu tiên hoàn chỉnh luồng end-to-end của từng phân hệ.
- Sử dụng Git để quản lý phiên bản mã nguồn.
- Dùng biến môi trường cho mật khẩu, JWT secret, SMTP và khóa dịch vụ ngoài.
- Thực hiện migration mới thay vì chỉnh sửa migration đã được áp dụng.

## 7.4. Phương pháp kiểm thử

- Unit test cho quy tắc và phép tính nghiệp vụ.
- Integration test cho repository, transaction và authorization.
- Concurrency test cho phân giường và thanh toán.
- Rollback test cho quy trình nhiều bước.
- Permission/ownership test cho API theo vai trò.
- Build/type-check frontend và kiểm tra quy tắc component giao diện.
- UAT theo vai trò sẽ được hoàn thiện trong Phase 8.

---

# 8. PHÂN TÍCH YÊU CẦU HỆ THỐNG

## 8.1. Yêu cầu chức năng

### 8.1.1. Xác thực và tài khoản

- Sinh viên tự đăng ký tài khoản nếu thông tin khớp hồ sơ do nhà trường cung cấp.
- Xác minh email bằng token; môi trường phát triển có thể hiển thị token trong log.
- Đăng nhập, đăng xuất, refresh token và lấy thông tin tài khoản hiện tại.
- Quên mật khẩu và đặt lại mật khẩu qua email.
- ADMIN tạo, khóa hoặc mở khóa tài khoản theo quyền.
- Điều hướng sau đăng nhập theo vai trò và hiển thị tài khoản đang đăng nhập.

### 8.1.2. Hồ sơ sinh viên

- Quản lý mã sinh viên, họ tên, email, số điện thoại, giới tính, lớp/khoa và thông tin liên hệ.
- Nhập danh sách sinh viên từ file CSV/Excel.
- File mẫu có tiêu đề tiếng Việt, dropdown cho trường enum, số điện thoại dạng text và cột tự giãn.
- File mẫu không chứa dữ liệu thật; file xuất danh sách mới chứa dữ liệu hệ thống.
- Tìm kiếm và lọc hồ sơ theo trạng thái.

### 8.1.3. Quản lý cơ sở vật chất

- Quản lý tòa nhà, tầng, phòng và giường.
- Loại phòng tiêu chuẩn 4, 6 hoặc 8 người quyết định sức chứa tối đa.
- Phòng có giới tính nam hoặc nữ phù hợp đối tượng đăng ký.
- Quản lý trạng thái phòng/giường: khả dụng, đã đầy, bảo trì hoặc ngừng hoạt động.
- Thêm ảnh phòng từ tệp trên máy; dùng ảnh mặc định nếu chưa có ảnh hoặc ảnh lỗi.
- Hiển thị sơ đồ phân cấp và danh sách phòng từ dữ liệu API thật.
- Quản lý bảng giá phòng theo thời gian hiệu lực.

### 8.1.4. Đăng ký nội trú và phân giường

- Sinh viên tạo hồ sơ đăng ký theo loại phòng, đối tượng phòng và ngày dự kiến nhận/trả.
- Sinh viên theo dõi hoặc hủy hồ sơ khi trạng thái cho phép.
- STAFF duyệt, từ chối và ghi lý do xử lý.
- STAFF chọn đúng phòng và giường còn trống để phân cho sinh viên.
- Không cho phép một sinh viên có hai phân giường đang hoạt động.
- Không cho phép hai sinh viên cùng giữ một giường đang hoạt động.
- Dùng khóa bản ghi và ràng buộc database để xử lý hai STAFF cùng chọn một giường.

### 8.1.5. Hợp đồng nội trú

- Tạo hợp đồng từ phân giường hợp lệ.
- Lưu snapshot giá thuê và tiền cọc tại thời điểm tạo hợp đồng.
- Kích hoạt, gia hạn, theo dõi hết hạn và thanh lý hợp đồng.
- Không có hợp đồng ACTIVE nếu assignment không còn hợp lệ.
- Sinh viên xem hợp đồng thuộc sở hữu của mình.

### 8.1.6. Điện, nước và đơn giá

- Quản lý công tơ điện/nước theo phòng.
- Nhập và lưu lịch sử chỉ số theo kỳ.
- Chặn chỉ số mới nhỏ hơn chỉ số trước, trừ nghiệp vụ reset được ghi nhận.
- Quản lý đơn giá phẳng có ngày hiệu lực.
- Tính mức tiêu thụ bằng chỉ số hiện tại trừ chỉ số trước.
- Phân bổ chi phí phòng theo số ngày cư trú của từng sinh viên.

### 8.1.7. Hóa đơn và thanh toán

- Xem trước hóa đơn trước khi phát hành.
- Tạo chi tiết phí phòng, điện, nước, dịch vụ và tiền phạt.
- Tính tổng tiền, giảm giá, tiền phạt, số đã thanh toán và số còn phải thu.
- Theo dõi trạng thái chưa thanh toán, thanh toán một phần, đã thanh toán và quá hạn.
- Sinh viên lọc lịch sử hóa đơn và thanh toán của mình.
- Hỗ trợ ghi nhận thanh toán trực tiếp.
- Hỗ trợ chuyển hướng và callback VNPay Sandbox có kiểm tra chữ ký, mã merchant và số tiền.
- Hỗ trợ thanh toán một phần nhưng cấm thanh toán vượt số dư.
- Bảo đảm idempotency và khóa bản ghi khi ghi nhận thanh toán.

### 8.1.8. Yêu cầu, chuyển phòng và trả phòng

- Sinh viên gửi yêu cầu hỗ trợ hoặc báo sự cố kèm tệp/hình ảnh.
- STAFF tiếp nhận, xử lý, hoàn tất, từ chối hoặc mở lại yêu cầu.
- Sinh viên có assignment và hợp đồng ACTIVE được gửi đơn chuyển phòng.
- STAFF kiểm tra thực tế, giới tính, sức chứa và giường đích trước khi chuyển.
- Quy trình chuyển phòng cập nhật assignment và trạng thái giường trong một transaction.
- Sinh viên gửi đơn trả phòng và theo dõi trạng thái.
- STAFF kiểm tra công nợ, tình trạng phòng, tiền cọc, hợp đồng và giải phóng giường.
- Nếu còn công nợ, đơn trả phòng chuyển sang trạng thái chờ thanh toán.

### 8.1.9. Vi phạm và thông báo

- STAFF lập biên bản vi phạm, loại vi phạm, mô tả và mức phạt.
- Khoản phạt có thể liên kết vào hóa đơn.
- Sinh viên chỉ xem được vi phạm của mình.
- Hệ thống tạo thông báo theo sự kiện nghiệp vụ.
- Hỗ trợ thông báo trong ứng dụng, WebSocket và email có cơ chế retry.

### 8.1.10. Dashboard và báo cáo

- Dashboard STAFF hiển thị số sinh viên đang ở, số phòng/giường, chỗ trống, tỷ lệ lấp đầy, hồ sơ chờ duyệt, hóa đơn chưa thu, công nợ, yêu cầu và vi phạm.
- Dashboard ADMIN hiển thị thống kê tài khoản, vai trò, trạng thái khóa/hoạt động và audit.
- Lọc theo khoảng ngày và tòa nhà.
- Biểu đồ tỷ lệ lấp đầy, tài chính theo tháng, loại vi phạm và audit.
- Báo cáo chi tiết về sinh viên nội trú, hợp đồng, tài chính và vận hành.
- Xuất CSV UTF-8 và Excel có định dạng.
- Cache dashboard bằng Redis với TTL; tự đọc PostgreSQL khi Redis tạm lỗi.

## 8.2. Yêu cầu phi chức năng

### Bảo mật

- Mật khẩu được mã hóa, không lưu dạng rõ.
- API yêu cầu xác thực và phân quyền ở backend.
- Kiểm tra ownership độc lập với quyền giao diện.
- JWT access token và refresh token có thời hạn riêng.
- Secret phải đọc từ biến môi trường, không commit vào mã nguồn.
- Tệp tải lên cần kiểm tra loại, kích thước và quyền truy cập.
- Hành động quan trọng được ghi audit log.

### Toàn vẹn dữ liệu

- Dùng foreign key, unique constraint, check constraint và index thích hợp.
- Nghiệp vụ nhiều bước phải dùng transaction.
- Dùng pessimistic lock và database constraint cho invariant quan trọng.
- Không hard delete dữ liệu đã phát sinh nghiệp vụ tài chính hoặc lịch sử.
- Redis không được dùng làm nguồn dữ liệu quyết định trạng thái nghiệp vụ.

### Hiệu năng và độ tin cậy

- Danh sách lớn có phân trang, tìm kiếm và lọc.
- Dashboard sử dụng cache có TTL và invalidation.
- Các truy vấn báo cáo có index hỗ trợ.
- Redis lỗi không làm sai dữ liệu trong PostgreSQL.
- Frontend lazy-load các thư viện nặng khi phù hợp.

### Khả dụng và trải nghiệm

- Giao diện responsive cho điện thoại, máy tính bảng và laptop/desktop.
- Hiển thị tiếng Việt; ngày hiển thị theo dạng ngày/tháng/năm.
- Loading, error, empty và disabled state rõ ràng.
- Các nút và form có style nhất quán.
- Không dùng trực tiếp thẻ tương tác native ở page; sử dụng component nền tảng dùng lại.
- GSAP dùng cho chuyển cảnh nhẹ; Three.js chỉ dùng ở khu vực trình bày, không cản thao tác nghiệp vụ.

---

# 9. MÔ HÌNH NGHIỆP VỤ VÀ QUY TẮC CỐT LÕI

## 9.1. Luồng nội trú chính

```text
Danh sách sinh viên hợp lệ
        ↓
Đăng ký và xác minh tài khoản
        ↓
Gửi hồ sơ đăng ký KTX
        ↓
STAFF duyệt hoặc từ chối
        ↓
Phân phòng và giường
        ↓
Tạo và kích hoạt hợp đồng
        ↓
Phát sinh điện, nước, hóa đơn và thanh toán
        ↓
Yêu cầu hỗ trợ / chuyển phòng / xử lý vi phạm
        ↓
Trả phòng, thanh lý hợp đồng và giải phóng giường
```

## 9.2. Các invariant quan trọng

- Một giường chỉ có tối đa một assignment ACTIVE.
- Một sinh viên chỉ có tối đa một assignment ACTIVE.
- Một sinh viên chỉ có tối đa một hợp đồng ACTIVE.
- Không tạo hợp đồng ACTIVE nếu assignment không hợp lệ.
- Không phân sinh viên vào phòng sai giới tính, quá sức chứa hoặc đang bảo trì.
- Tổng các khoản chi tiết phải khớp tổng hóa đơn.
- Tổng số tiền thanh toán thành công không vượt tổng hóa đơn.
- Payment callback lặp lại không được ghi nhận thanh toán hai lần.
- Chỉ số điện/nước mới không nhỏ hơn chỉ số trước nếu không có reset hợp lệ.
- Chuyển/trả phòng lỗi giữa chừng phải rollback toàn bộ thay đổi liên quan.
- USER chỉ được truy cập dữ liệu thuộc sở hữu của mình.

## 9.3. Cách tính chi phí điện nước

Mức tiêu thụ trong kỳ:

```text
Mức tiêu thụ = Chỉ số hiện tại − Chỉ số kỳ trước
```

Chi phí của phòng:

```text
Chi phí phòng = Mức tiêu thụ × Đơn giá có hiệu lực
```

Phân bổ cho sinh viên:

```text
Chi phí sinh viên
= Chi phí phòng × Số ngày cư trú của sinh viên / Tổng resident-day của phòng
```

Sai số làm tròn được xử lý để tổng chi tiết luôn bằng tổng chi phí của phòng.

---

# 10. KIẾN TRÚC HỆ THỐNG

## 10.1. Kiến trúc tổng thể

Hệ thống sử dụng kiến trúc modular monolith, tách frontend và backend qua REST API.

```text
Trình duyệt người dùng
        ↓ HTTPS / REST / WebSocket
Vue 3 + TypeScript + Tailwind CSS
        ↓ Axios + JWT
Spring Boot REST API
        ├── Security / RBAC / Ownership
        ├── Controller / DTO / Validation
        ├── Service / Transaction / Business Rule
        ├── Repository / JPA / JDBC reporting
        ├── Notification / WebSocket / Email
        └── Cache abstraction
              ↓                 ↓
         PostgreSQL          Redis
              ↓
        VNPay Sandbox / SMTP
```

## 10.2. Kiến trúc backend

- **Controller:** tiếp nhận request, validation đầu vào và trả response chuẩn.
- **DTO:** tách dữ liệu API khỏi JPA entity.
- **Service:** chứa quy tắc nghiệp vụ, ownership và transaction boundary.
- **Repository:** truy cập dữ liệu bằng Spring Data JPA; báo cáo tổng hợp dùng truy vấn phù hợp.
- **Security:** Spring Security, JWT và method authorization.
- **Migration:** Flyway quản lý phiên bản schema và dữ liệu seed.
- **Cache:** Spring Cache và Redis; có cache error handler để fallback.
- **Integration:** SMTP, WebSocket và VNPay Sandbox.

## 10.3. Kiến trúc frontend

- Vue 3 Composition API và TypeScript.
- Vue Router quản lý route và route guard theo vai trò.
- Pinia quản lý trạng thái xác thực phía client.
- Axios giao tiếp REST API và xử lý token.
- Tailwind CSS xây dựng giao diện responsive.
- Base component cho button, label, field, select, dialog, table và badge.
- GSAP dùng cho reveal/transition có kiểm soát.
- Three.js dùng cho hiệu ứng trình bày ở khu vực phù hợp.
- ExcelJS/XLSX phục vụ nhập và xuất dữ liệu bảng tính.

---

# 11. CÔNG NGHỆ SỬ DỤNG

| Nhóm | Công nghệ | Mục đích |
|---|---|---|
| Backend | Java 21 | Ngôn ngữ phát triển backend |
| Framework | Spring Boot 3.5.1 | Xây dựng REST API và ứng dụng server |
| Security | Spring Security, JWT | Xác thực và phân quyền |
| ORM | Spring Data JPA, Hibernate | Ánh xạ và truy vấn dữ liệu |
| Database | PostgreSQL 16 | Nguồn dữ liệu nghiệp vụ chính |
| Cache | Redis 7 | Cache dữ liệu dashboard và tối ưu hiệu năng |
| Migration | Flyway | Quản lý phiên bản schema |
| Realtime | WebSocket | Thông báo thời gian thực |
| Email | Spring Mail, Thymeleaf | Gửi email xác minh và thông báo |
| API docs | Springdoc OpenAPI / Swagger | Mô tả và kiểm thử API |
| Monitoring | Spring Actuator, Prometheus metrics | Health check và chỉ số vận hành |
| Frontend | Vue 3.5, TypeScript | Xây dựng giao diện người dùng |
| Build frontend | Vite 7 | Dev server và production build |
| UI | Tailwind CSS 4 | Design token và responsive layout |
| State | Pinia | Quản lý trạng thái frontend |
| Animation | GSAP, Three.js | Chuyển cảnh và hiệu ứng trình bày |
| Spreadsheet | ExcelJS, XLSX | Nhập/xuất Excel |
| Payment | VNPay Sandbox | Thanh toán trực tuyến thử nghiệm |
| Container | Docker, Docker Compose | Khởi tạo PostgreSQL và Redis khi phát triển |
| Testing | JUnit 5, Spring Boot Test, Spring Security Test, H2 | Kiểm thử backend tự động |

---

# 12. THIẾT KẾ DỮ LIỆU KHÁI QUÁT

## 12.1. Nhóm tài khoản và hồ sơ

- `users`: thông tin đăng nhập, email, mật khẩu mã hóa, role và trạng thái tài khoản.
- `user_profiles`: mã sinh viên, họ tên, giới tính, số điện thoại, lớp/khoa và thông tin cá nhân.
- `student_registry`: danh sách sinh viên đủ điều kiện đăng ký KTX.
- `token_sessions`: refresh token hoặc phiên đăng nhập.
- `email_verification_tokens`, `password_reset_tokens`: xác minh email và đặt lại mật khẩu.

## 12.2. Nhóm cơ sở vật chất

- `buildings`: tòa nhà.
- `floors`: tầng thuộc tòa nhà.
- `rooms`: phòng, loại phòng, giới tính, sức chứa, trạng thái và ảnh.
- `beds`: giường thuộc phòng và trạng thái sử dụng.
- `price_policies`: chính sách giá phòng theo thời gian hiệu lực.

## 12.3. Nhóm nội trú và hợp đồng

- `registrations`: hồ sơ đăng ký nội trú.
- `room_assignments`: lịch sử phân giường.
- `contracts`: hợp đồng, giá thuê, tiền cọc và thời hạn.
- `transfer_requests`: đơn chuyển phòng.
- `return_requests`: đơn trả phòng, kiểm tra công nợ và quyết toán tiền cọc.

## 12.4. Nhóm tài chính

- `utility_meters`: công tơ điện/nước theo phòng.
- `meter_readings`: lịch sử chỉ số.
- `utility_tariffs`: đơn giá theo thời gian hiệu lực.
- `invoices`: hóa đơn theo sinh viên và kỳ.
- `invoice_items`: chi tiết tiền phòng, điện, nước, dịch vụ và tiền phạt.
- `payments`: giao dịch thanh toán trực tiếp hoặc VNPay.

## 12.5. Nhóm vận hành

- `request_types`, `requests`, `request_attachments`: yêu cầu hỗ trợ và tệp đính kèm.
- `violations`: biên bản vi phạm.
- `notifications`: thông báo cho người dùng.
- `audit_logs`: lịch sử thao tác quan trọng.

## 12.6. Quan hệ dữ liệu chính

```text
Building 1 ── n Floor 1 ── n Room 1 ── n Bed
User 1 ── n Registration
User 1 ── n RoomAssignment n ── 1 Bed
RoomAssignment 1 ── n Contract
Contract 1 ── n Invoice 1 ── n InvoiceItem
Invoice 1 ── n Payment
Room 1 ── n UtilityMeter 1 ── n MeterReading
User 1 ── n Request / TransferRequest / ReturnRequest / Violation / Notification
```

---

# 13. THIẾT KẾ GIAO DIỆN VÀ TRẢI NGHIỆM

## 13.1. Nguyên tắc thiết kế

- Giao diện hiện đại, rõ ràng, ưu tiên khả năng đọc và thao tác nghiệp vụ.
- Thống nhất màu sắc, khoảng cách, typography, radius, shadow và trạng thái tương tác.
- Button có cùng hệ thống kích thước và biến thể; không dùng button rời rạc khác style.
- Label, input, select, textarea, dialog và table được đóng gói thành custom component.
- Trạng thái nghiệp vụ dài không bị xuống dòng gây lệch bố cục khi đủ không gian.
- Enum từ backend được chuyển sang tiếng Việt ở lớp hiển thị nhưng không sửa payload gửi API.
- Ngày tháng hiển thị dạng `dd/MM/yyyy`; dữ liệu API vẫn dùng chuẩn ISO.
- Có ảnh mặc định khi phòng chưa có ảnh.
- Không lạm dụng icon; ưu tiên nội dung, ảnh và danh sách dễ đọc.

## 13.2. Responsive

- Điện thoại: bố cục một cột, action dễ bấm và bảng có phương án cuộn ngang.
- Máy tính bảng: hai cột tùy nội dung.
- Laptop/desktop: sidebar, dashboard nhiều cột và bảng dữ liệu đầy đủ.
- Hiệu ứng GSAP/Three.js phải giảm hoặc tắt khi thiết bị yếu hoặc người dùng bật reduced motion.

## 13.3. Các màn hình chính

- Trang chủ giới thiệu KTX và loại phòng từ dữ liệu thật.
- Đăng ký, xác minh email và đăng nhập.
- Cổng sinh viên: hồ sơ nội trú, hóa đơn, thanh toán, yêu cầu và thông báo.
- Danh sách sinh viên và nhập/xuất dữ liệu.
- Sơ đồ tòa–tầng–phòng–giường.
- Đăng ký và phân phòng.
- Hợp đồng nội trú.
- Hóa đơn, điện nước và giao dịch.
- Yêu cầu, chuyển phòng, trả phòng và vi phạm.
- Dashboard và báo cáo.

---

# 14. KẾT QUẢ ĐÃ THỰC HIỆN ĐẾN HIỆN TẠI

## 14.1. Tổng quan tiến độ

| Giai đoạn | Nội dung | Trạng thái |
|---|---|---|
| Phase 0 | Chốt BA, kiến trúc, state transition, RBAC và quy tắc dữ liệu | Hoàn thành |
| Phase 1 | Foundation, xác thực, RBAC, hồ sơ sinh viên và design system | Hoàn thành |
| Phase 2 | Quản lý tòa nhà, tầng, phòng, giường, giá và hình ảnh | Hoàn thành |
| Phase 3 | Đăng ký KTX, duyệt hồ sơ và phân giường | Hoàn thành |
| Phase 4 | Tạo, kích hoạt, gia hạn và thanh lý hợp đồng | Hoàn thành |
| Phase 5 | Điện nước, hóa đơn, thanh toán trực tiếp và VNPay Sandbox | Hoàn thành |
| Phase 6 | Yêu cầu, chuyển/trả phòng, vi phạm và thông báo | Hoàn thành |
| Phase 7 | Dashboard, báo cáo, CSV/Excel và Redis cache chịu lỗi | Hoàn thành |
| Phase 8 | Hardening, UAT, tài liệu triển khai và release | Chưa thực hiện |

Tiến độ hiện tại theo checklist kỹ thuật là **8/9 phase**.

## 14.2. Kết quả nổi bật

- Các màn hình frontend đã sử dụng dữ liệu API thật cho các phân hệ đã triển khai.
- Đã có tài khoản demo cho ADMIN, STAFF và USER phục vụ kiểm thử.
- Đã xử lý transaction và concurrency cho phân giường và thanh toán.
- Đã có rollback test cho các luồng nghiệp vụ quan trọng.
- Đã có kiểm tra quyền và ownership cho nhiều luồng USER/STAFF/ADMIN.
- Đã có UAT tự động cho vòng đời hợp đồng.
- Đã có preview hóa đơn và bộ lọc lịch sử tài chính.
- Đã tích hợp VNPay Sandbox thay cho luồng giả lập nội bộ.
- Đã có thông báo in-app, WebSocket và email retry.
- Dashboard và báo cáo sử dụng dữ liệu PostgreSQL thật; Redis lỗi vẫn fallback được.
- Backend đã chạy thành công **51 test, 0 failure, 0 error** tại mốc hoàn thành Phase 7.
- Frontend production build và quy tắc không dùng native interactive element ngoài base component đã pass.

## 14.3. Hạn chế hiện tại

- Chưa chạy UAT chính thức với người dùng cuối và chưa có biên bản nghiệm thu.
- Chưa hoàn thành security review, dependency vulnerability scan và load test toàn hệ thống.
- Chưa rehearsal backup/restore, deploy và rollback trên môi trường gần production.
- Chưa có bộ frontend component/E2E test đạt ngưỡng chính thức.
- Bundle frontend còn tương đối lớn do thư viện Excel; cần tối ưu code splitting ở Phase 8.
- Chưa triển khai lưu trữ tệp production và chưa có cơ chế hoàn tiền tự động.

---

# 15. KẾ HOẠCH THỰC HIỆN TIẾP THEO

## 15.1. Phase 8 — Hardening, UAT và Release

### Rà soát toàn vẹn dữ liệu

- Kiểm tra lại toàn bộ foreign key, unique constraint, check constraint và index.
- Chạy lại test invariant cho giường, assignment, hợp đồng, hóa đơn và payment.
- Mở rộng test đồng thời cho duyệt hồ sơ, phân giường và thanh toán.

### Rà soát bảo mật

- Kiểm tra authentication cho toàn bộ endpoint.
- Kiểm tra role, permission và ownership.
- Rà soát CORS, CSRF strategy, JWT secret và thời hạn token.
- Bổ sung rate limiting phù hợp.
- Kiểm tra bảo mật upload và tránh lộ secret/PII trong log.
- Quét lỗ hổng dependency.

### Kiểm tra hiệu năng và độ tin cậy

- Phân tích N+1 query và query plan của API/report nặng.
- Thực hiện load test cho luồng đăng nhập, đăng ký, dashboard và thanh toán.
- Kiểm tra cache hit/miss, invalidation và Redis unavailable.
- Diễn tập backup/restore PostgreSQL.
- Kiểm tra scheduled job khi triển khai nhiều instance.

### Hoàn thiện frontend

- Keyboard-only và ARIA review.
- Kiểm tra reduced motion và WebGL fallback.
- Kiểm tra thiết bị di động hoặc cấu hình yếu.
- Phát hiện memory leak của GSAP/Three.js.
- Tối ưu bundle size và lazy loading.
- Kiểm tra không có route/action trái quyền.

### UAT, tài liệu và phát hành

- Chạy migration trên database sạch và database gần production.
- Hoàn thiện Swagger/OpenAPI.
- Hoàn thiện hướng dẫn cài đặt, cấu hình và triển khai.
- Lập UAT checklist riêng cho USER, STAFF và ADMIN.
- Ghi nhận, phân loại và sửa lỗi UAT.
- Xây dựng release checklist và rollback plan.

---

# 16. KẾ HOẠCH TIẾN ĐỘ ĐỀ XUẤT

> Điều chỉnh ngày bắt đầu/kết thúc theo lịch chính thức của giảng viên và nhà trường.

| STT | Công việc | Kết quả đầu ra | Trạng thái |
|---:|---|---|---|
| 1 | Khảo sát, phân tích yêu cầu và chốt phạm vi | BA specification, actor, use case, business rules | Hoàn thành |
| 2 | Thiết kế kiến trúc, database và phân quyền | Kiến trúc, ERD, RBAC, state transition | Hoàn thành |
| 3 | Xây dựng nền tảng xác thực và hồ sơ | API/UI auth, profile, registry | Hoàn thành |
| 4 | Xây dựng quản lý cơ sở vật chất | Tòa, tầng, phòng, giường, giá, ảnh | Hoàn thành |
| 5 | Xây dựng đăng ký và phân phòng | Registration, approval, assignment | Hoàn thành |
| 6 | Xây dựng hợp đồng | Tạo, kích hoạt, gia hạn, thanh lý | Hoàn thành |
| 7 | Xây dựng tài chính và thanh toán | Meter, invoice, payment, VNPay | Hoàn thành |
| 8 | Xây dựng vận hành và thông báo | Request, transfer, return, violation, notification | Hoàn thành |
| 9 | Xây dựng dashboard và báo cáo | KPI, biểu đồ, CSV, Excel | Hoàn thành |
| 10 | Hardening và kiểm thử tổng thể | Security, performance, concurrency, E2E | Chưa thực hiện |
| 11 | UAT và sửa lỗi | Biên bản UAT và danh sách defect đã xử lý | Chưa thực hiện |
| 12 | Hoàn thiện báo cáo và phát hành | Tài liệu đồ án, hướng dẫn deploy, bản demo | Chưa thực hiện |

---

# 17. KẾ HOẠCH KIỂM THỬ VÀ ĐÁNH GIÁ

## 17.1. Kiểm thử chức năng

- Đăng ký và xác minh tài khoản.
- Đăng nhập và điều hướng đúng vai trò.
- Nhập/xuất danh sách sinh viên.
- Tạo tòa, tầng, phòng, giường và bảng giá.
- Đăng ký, duyệt và phân giường.
- Tạo, kích hoạt, gia hạn và thanh lý hợp đồng.
- Nhập chỉ số, tạo đơn giá, preview và phát hành hóa đơn.
- Thanh toán trực tiếp và VNPay Sandbox.
- Gửi và xử lý yêu cầu, chuyển phòng, trả phòng và vi phạm.
- Nhận thông báo và xem dashboard/báo cáo.

## 17.2. Kiểm thử quy tắc và lỗi

- Dữ liệu không hợp lệ và chuyển trạng thái sai.
- Sinh viên truy cập dữ liệu của người khác.
- STAFF/ADMIN gọi API ngoài quyền.
- Hai STAFF chọn cùng một giường.
- Hai request thanh toán đồng thời hoặc callback lặp.
- Lỗi giữa chừng khi chuyển phòng, trả phòng hoặc thanh toán.
- Redis mất kết nối.
- File upload sai loại hoặc vượt giới hạn.

## 17.3. Tiêu chí đánh giá

- Đáp ứng đầy đủ các use case trong phạm vi MVP.
- Không vi phạm invariant dữ liệu cốt lõi.
- Các API quan trọng kiểm tra đúng quyền và ownership.
- Các giao dịch nhiều bước rollback đúng khi lỗi.
- Giao diện hoạt động trên mobile, tablet và desktop.
- Các luồng chính đạt UAT theo từng vai trò.
- Không còn lỗi blocker hoặc critical trước khi phát hành.
- Có tài liệu chạy, triển khai, backup và rollback.

---

# 18. SẢN PHẨM DỰ KIẾN BÀN GIAO

1. Mã nguồn backend Spring Boot.
2. Mã nguồn frontend Vue 3 và Tailwind CSS.
3. Bộ Flyway migration và dữ liệu demo.
4. Cấu hình Docker/Docker Compose cho PostgreSQL và Redis.
5. Tài liệu đặc tả nghiệp vụ.
6. Tài liệu kiến trúc, database và phân quyền.
7. Swagger/OpenAPI của backend.
8. Bộ test tự động và kết quả kiểm thử.
9. UAT checklist theo ba vai trò.
10. Hướng dẫn cài đặt, cấu hình và chạy dự án.
11. Hướng dẫn triển khai, backup và rollback.
12. Báo cáo đồ án và slide thuyết trình.
13. Bản demo hệ thống.

---

# 19. KẾT QUẢ KỲ VỌNG

Sau khi hoàn thành, hệ thống dự kiến đạt được các kết quả:

- Số hóa xuyên suốt vòng đời nội trú của sinh viên.
- Giảm thao tác thủ công và sai lệch giữa dữ liệu phòng, hợp đồng và tài chính.
- Minh bạch hóa trạng thái hồ sơ, hóa đơn và thanh toán cho sinh viên.
- Hỗ trợ nhân viên theo dõi chỗ trống, công nợ, yêu cầu và vi phạm tập trung.
- Bảo đảm các quy tắc dữ liệu quan trọng ngay cả khi có thao tác đồng thời.
- Cung cấp số liệu dashboard và báo cáo phục vụ ra quyết định.
- Có kiến trúc đủ rõ để mở rộng lưu trữ cloud, thanh toán production hoặc phân quyền theo tòa sau này.

---

# 20. RỦI RO VÀ BIỆN PHÁP GIẢM THIỂU

| Rủi ro | Ảnh hưởng | Biện pháp |
|---|---|---|
| Yêu cầu nghiệp vụ thay đổi muộn | Thay đổi database và API | Quản lý thay đổi qua BA và decision log |
| Phân giường đồng thời | Trùng giường, sai dữ liệu | Transaction, pessimistic lock và unique constraint |
| Callback thanh toán lặp | Ghi nhận tiền hai lần | Idempotency key, kiểm tra chữ ký và khóa invoice |
| Redis mất kết nối | Dashboard lỗi | Cache error handler và fallback PostgreSQL |
| Lộ secret SMTP/VNPay/JWT | Mất an toàn hệ thống | Biến môi trường, `.env.example` chỉ chứa placeholder |
| File upload độc hại | Rủi ro bảo mật | Kiểm tra MIME, phần mở rộng, dung lượng và ownership |
| Dữ liệu demo khác production | Migration hoặc query lỗi | Test database sạch và database gần production |
| Giao diện nặng trên thiết bị yếu | Trải nghiệm kém | Lazy load, giảm motion, WebGL fallback, tối ưu bundle |
| Sai lệch phép tính tài chính | Sai công nợ | BigDecimal/NUMERIC, snapshot đơn giá và unit test |
| Thiếu thời gian UAT | Lỗi nghiệp vụ chưa phát hiện | Ưu tiên luồng cốt lõi và lập checklist theo vai trò |

---

# 21. HƯỚNG PHÁT TRIỂN

- Phân quyền STAFF theo từng tòa nhà hoặc khu vực quản lý.
- Lưu ảnh/tệp bằng MinIO hoặc S3.
- Tích hợp cổng thanh toán production và quy trình refund.
- Hỗ trợ đơn giá điện nước lũy tiến.
- Tạo hợp đồng điện tử và ký số.
- Ứng dụng di động hoặc Progressive Web App.
- QR check-in/check-out và xác nhận bàn giao tài sản.
- Tích hợp hệ thống sinh viên của nhà trường qua API thay cho file.
- Dashboard dự báo công suất phòng và công nợ.
- Tích hợp chatbot hỗ trợ tra cứu quy định và hướng dẫn sinh viên sau khi phạm vi nghiệp vụ được phê duyệt.

---

# 22. CẤU TRÚC BÁO CÁO ĐỒ ÁN DỰ KIẾN

## Chương 1. Tổng quan đề tài

- Lý do chọn đề tài.
- Mục tiêu, đối tượng và phạm vi.
- Phương pháp thực hiện.
- Bố cục báo cáo.

## Chương 2. Cơ sở lý thuyết và công nghệ

- Kiến trúc ứng dụng web và REST API.
- Spring Boot, Spring Security và JWT.
- Vue.js, TypeScript và Tailwind CSS.
- PostgreSQL, transaction, locking và indexing.
- Redis cache.
- WebSocket, SMTP và VNPay.

## Chương 3. Phân tích và thiết kế hệ thống

- Actor và use case.
- Quy trình nghiệp vụ và state transition.
- Yêu cầu chức năng/phi chức năng.
- Kiến trúc hệ thống.
- ERD và thiết kế cơ sở dữ liệu.
- Phân quyền và ownership.
- Thiết kế giao diện.

## Chương 4. Xây dựng hệ thống

- Cấu trúc backend.
- Cấu trúc frontend.
- Triển khai các phân hệ chính.
- Tích hợp PostgreSQL, Redis, email, WebSocket và VNPay.
- Xử lý transaction, concurrency và idempotency.

## Chương 5. Kiểm thử và đánh giá

- Môi trường kiểm thử.
- Unit test và integration test.
- Permission, ownership, rollback và concurrency test.
- UAT theo vai trò.
- Kết quả, hạn chế và đánh giá.

## Chương 6. Kết luận và hướng phát triển

- Kết quả đạt được.
- Hạn chế.
- Hướng phát triển tiếp theo.

---

# 23. TÀI LIỆU THAM KHẢO DỰ KIẾN

1. Tài liệu chính thức Java 21.
2. Tài liệu Spring Boot 3 và Spring Framework.
3. Tài liệu Spring Security và OAuth2 Resource Server.
4. Tài liệu PostgreSQL về transaction, constraint và locking.
5. Tài liệu Redis và Spring Cache.
6. Tài liệu Vue 3, Vue Router và Pinia.
7. Tài liệu TypeScript và Vite.
8. Tài liệu Tailwind CSS.
9. Tài liệu VNPay Sandbox và quy trình kiểm tra chữ ký.
10. Tài liệu OWASP về bảo mật ứng dụng web và API.

> Khi hoàn thiện báo cáo Word, cần chuẩn hóa tài liệu tham khảo theo mẫu trích dẫn do khoa/trường quy định và bổ sung ngày truy cập đối với tài liệu trực tuyến.

---

# 24. ĐỀ XUẤT NỘI DUNG TRAO ĐỔI VỚI GIẢNG VIÊN HƯỚNG DẪN

1. Tên đề tài và phạm vi MVP đã phù hợp chưa?
2. Có cần giới hạn bớt phân hệ để tập trung sâu hơn vào một nhóm nghiệp vụ không?
3. Có yêu cầu bắt buộc về sơ đồ UML, số lượng use case hoặc biểu mẫu trong báo cáo không?
4. Tiêu chí UAT và số lượng test case tối thiểu là bao nhiêu?
5. Có yêu cầu triển khai hệ thống lên server công khai hay chỉ cần demo local?
6. Có cần tích hợp thanh toán thật hay VNPay Sandbox là đủ?
7. Có cần trình bày benchmark hiệu năng hoặc so sánh giải pháp không?
8. Mẫu Word, font, cỡ chữ, giãn dòng, căn lề và định dạng tài liệu tham khảo theo quy định nào?

---

# 25. Ý KIẾN CỦA GIẢNG VIÊN HƯỚNG DẪN

............................................................................................................................

............................................................................................................................

............................................................................................................................

............................................................................................................................

---

# 26. XÁC NHẬN

| Sinh viên thực hiện | Giảng viên hướng dẫn |
|---|---|
| Ký và ghi rõ họ tên | Ký và ghi rõ họ tên |
|  |  |
|  |  |

