# Hiển thị lỗi nghiệp vụ và lỗi hệ thống

## Hành vi chung

- Lỗi HTTP được chuẩn hóa trong `src/utils/apiError.ts` theo mã lỗi hiện có của backend; không đổi request hoặc giá trị enum gửi đi.
- Có hướng dẫn tiếng Việt cho đăng nhập/xác minh, hồ sơ sinh viên, tòa/tầng/phòng/giường, phân phòng, hợp đồng, điện nước, hóa đơn, thanh toán, yêu cầu hỗ trợ và vận hành nội trú.
- Thông báo lỗi giữ lại trong form/hộp thoại đến khi người dùng sửa, gửi lại, đóng hoặc chuyển trang. Với thao tác ngoài form, thông báo hiển thị trong một bảng nổi có thể đóng.
- Trường liên quan có viền lỗi, mô tả dưới ô và `aria-invalid`/`aria-describedby`. Các nút trong thông báo đưa người dùng đến đúng ô cần kiểm tra.
- Backend hiện chỉ trả một lỗi validation dạng `field: message`. Frontend nhận dạng trường đó; đồng thời hỗ trợ mảng/object field errors nếu backend bổ sung sau này.
- Không tự đoán chính xác một trường sai khi backend chỉ báo thông tin hồ sơ không khớp; cả bốn trường đối chiếu được chỉ rõ.
- Lỗi mạng, sự cố máy chủ và thiếu quyền có hướng dẫn riêng, không đánh dấu ngẫu nhiên ô nhập.
- Không hiển thị HTML, SQL, Java exception, tên trường kỹ thuật hoặc enum từ response không nhận dạng được.

## Chống thông báo sai hoặc gây nhầm

- Response trễ không đánh dấu dữ liệu người dùng đã sửa và không giành tiêu điểm khi họ đang sửa.
- Response của hộp thoại đã đóng hoặc trang đã rời đi không tạo lại lỗi trên màn hình mới.
- Lỗi đăng nhập 401 không làm tải lại trang đăng nhập và mất thông báo.
- Phiên hết hạn có hướng dẫn đăng nhập lại. Nếu chỉ mất mạng lúc làm mới phiên, giữ phiên và màn hình đang thao tác thay vì tự đăng xuất.
- Đổi trạng thái sinh viên thất bại giữ nguyên trạng thái cũ; không còn giả lập thành công.
- Yêu cầu hỗ trợ đã tạo nhưng tệp tải thất bại giữ lại mã yêu cầu. Nút gửi lại chỉ tải lại tệp, không tạo yêu cầu trùng.
- Thông báo thanh toán không tự khẳng định chưa trừ tiền khi chưa xác minh được. Hướng dẫn kiểm tra lịch sử trước khi thử lại.
- Thông báo toast trùng nội dung lỗi đang hiển thị trong form được bỏ qua để tránh che ô nhập và đọc hai lần bằng screen reader.

## Cấu trúc

- `src/utils/apiError.ts`: giải nghĩa mã lỗi và validation.
- `src/composables/useApiFeedback.ts`: giữ lỗi theo thao tác/form, nhận diện trường theo ID, bỏ response trễ.
- `src/components/base/BaseErrorSummary.vue`: thông báo giữ lại và liên kết tới trường cần sửa.
- `BaseForm`, `BaseModal`, `BaseField`, `BaseInput`, `BaseSelect`, `BaseTextarea`, `BaseFileInput`: tích hợp dùng chung.
- Các màn hình dùng `apiErrorMessage(cause, 'Hướng dẫn theo ngữ cảnh')` thay cho đọc raw message.

Khi thêm field mới, cập nhật bảng alias trong `useApiFeedback.ts` hoặc giữ ID đúng quy ước hiện tại. Không ánh xạ lỗi bằng dữ liệu người dùng nhập.

## Kiểm thử

```powershell
npm run test:errors
npm run typecheck
npm run lint:ui
npm run lint:a11y
npm run build
```

Kiểm thử trên Chrome/Edge headless, toàn bộ API được giả lập và chặn trước khi ra mạng:

```powershell
# Terminal 1
npm run dev -- --host 127.0.0.1 --port 4178 --strictPort

# Terminal 2 (tự nhận Chrome/Edge ở đường dẫn cài mặc định)
npm run test:errors:browser
# Có thể đặt CHROME_PATH và FE_TEST_URL để dùng trình duyệt/cổng khác.
```

Kết quả ngày 29/10/2026: 12/12 test giải nghĩa lỗi và 11 nhóm kiểm tra trên trình duyệt đạt. Đã kiểm tra đăng nhập sai, máy chủ lỗi, mất mạng, response trễ, hồ sơ trường không khớp, validation tiếng Anh, trùng mã tòa nhà trong modal, thanh toán vượt công nợ, đổi trạng thái sinh viên thất bại, ngày đăng ký sai, lỗi tải tệp sau khi đã tạo yêu cầu và mất mạng lúc làm mới phiên. Kiểm tra thêm màn hình điện thoại rộng 390 px không bị tràn ngang. 90 request API trong lượt kiểm tra cuối đều được giả lập. Ảnh kiểm tra nằm ở `test-results/error-feedback/` và được gitignore.

Đây là kiểm thử hiển thị và hành vi frontend với response giả lập. Không thay thế kiểm thử nghiệp vụ backend hoặc UAT toàn bộ vai trò trên dữ liệu thật.
