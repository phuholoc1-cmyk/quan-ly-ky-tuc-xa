const enumLabels: Record<string, string> = {
  // Tài khoản và trạng thái chung
  ACTIVE: 'Đang hoạt động',
  INACTIVE: 'Tạm ngưng',
  PENDING: 'Đang xử lý',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Đã từ chối',
  CANCELLED: 'Đã hủy',
  DRAFT: 'Bản nháp',
  EXPIRED: 'Hết hạn',
  TERMINATED: 'Đã thanh lý',
  ENDED: 'Đã kết thúc',

  // Phòng và giường
  AVAILABLE: 'Còn chỗ',
  FULL: 'Đã đầy',
  MAINTENANCE: 'Bảo trì',
  OCCUPIED: 'Đang sử dụng',
  STANDARD_8: 'Phòng tiêu chuẩn 8 người',
  STANDARD_6: 'Phòng tiêu chuẩn 6 người',
  PREMIUM_4: 'Phòng chất lượng cao 4 người',
  MALE: 'Nam',
  FEMALE: 'Nữ',
  MIXED: 'Nam và nữ',

  // Tài chính
  ISSUED: 'Chưa thanh toán',
  PARTIALLY_PAID: 'Thanh toán một phần',
  PAID: 'Đã thanh toán',
  OVERDUE: 'Quá hạn',
  SUCCESS: 'Thành công',
  FAILED: 'Thất bại',
  CASH: 'Tiền mặt',
  VNPAY: 'VNPay',
  BANK_TRANSFER: 'Chuyển khoản',
  ELECTRICITY: 'Điện',
  WATER: 'Nước',

  // Vận hành nội trú
  DEBT_PENDING: 'Chờ hoàn tất công nợ',
  COMPLETED: 'Đã hoàn tất',
  RECORDED: 'Đã ghi nhận',
  APPEALED: 'Đang khiếu nại',
  RESOLVED: 'Đã xử lý',
  DISCIPLINE: 'Vi phạm nội quy',
  PROPERTY_DAMAGE: 'Hư hỏng tài sản',
  SAFETY: 'An toàn',
  NOISE: 'Tiếng ồn',
  OTHER: 'Khác',

  // Nhật ký hệ thống
  LOGIN: 'Đăng nhập',
  LOGOUT: 'Đăng xuất',
  REGISTER: 'Đăng ký tài khoản',
  IMPORT_STUDENT_REGISTRY: 'Nhập danh sách sinh viên',
  UPDATE_STUDENT_REGISTRY: 'Cập nhật hồ sơ sinh viên',
  ACTIVATE_STUDENT: 'Kích hoạt sinh viên',
  DEACTIVATE_STUDENT: 'Tạm ngưng sinh viên',
  CREATE_REGISTRATION: 'Tạo hồ sơ nội trú',
  CANCEL_REGISTRATION: 'Hủy hồ sơ nội trú',
  APPROVE_REGISTRATION: 'Duyệt hồ sơ nội trú',
  REJECT_REGISTRATION: 'Từ chối hồ sơ nội trú',
  CREATE_ASSIGNMENT: 'Phân giường',
  END_ASSIGNMENT: 'Kết thúc phân giường',
  CREATE_CONTRACT: 'Tạo hợp đồng',
  ACTIVATE_CONTRACT: 'Kích hoạt hợp đồng',
  RENEW_CONTRACT: 'Gia hạn hợp đồng',
  TERMINATE_CONTRACT: 'Thanh lý hợp đồng',
  EXPIRE_CONTRACT: 'Hợp đồng hết hạn',
  CREATE_METER: 'Thêm công tơ',
  RECORD_METER_READING: 'Ghi chỉ số công tơ',
  CREATE_TARIFF: 'Thêm đơn giá',
  ISSUE_INVOICE: 'Phát hành hóa đơn',
  RECORD_PAYMENT: 'Ghi nhận thanh toán',
  CREATE_SUPPORT_REQUEST: 'Tạo yêu cầu hỗ trợ',
  PROCESS_SUPPORT_REQUEST: 'Xử lý yêu cầu hỗ trợ',
  REOPEN_SUPPORT_REQUEST: 'Mở lại yêu cầu hỗ trợ',
  ADD_REQUEST_ATTACHMENT: 'Thêm tệp yêu cầu',
  CREATE_TRANSFER_REQUEST: 'Tạo đơn chuyển phòng',
  APPROVE_TRANSFER: 'Duyệt chuyển phòng',
  REJECT_TRANSFER: 'Từ chối chuyển phòng',
  CREATE_RETURN_REQUEST: 'Tạo đơn trả phòng',
  PROCESS_RETURN: 'Xử lý trả phòng',
  COMPLETE_RETURN: 'Hoàn tất trả phòng',
  REJECT_RETURN: 'Từ chối trả phòng',
  CREATE_VIOLATION: 'Lập biên bản vi phạm',
  APPEAL_VIOLATION: 'Khiếu nại vi phạm',
  RESOLVE_VIOLATION: 'Xử lý vi phạm',
  MARK_NOTIFICATION_READ: 'Đọc thông báo',
  USER: 'Tài khoản',
  REGISTRATION: 'Hồ sơ nội trú',
  ROOM_ASSIGNMENT: 'Phân giường',
  CONTRACT: 'Hợp đồng',
  BILLING: 'Hóa đơn và thanh toán',
  SUPPORT_REQUEST: 'Yêu cầu hỗ trợ',
  TRANSFER_REQUEST: 'Đơn chuyển phòng',
  RETURN_REQUEST: 'Đơn trả phòng',
  VIOLATION: 'Biên bản vi phạm',
  NOTIFICATION: 'Thông báo',
  STUDENT_REGISTRY: 'Hồ sơ sinh viên',
  SYSTEM: 'Hệ thống',
}

export function enumLabel(value?: string | null, fallback = 'Chưa cập nhật') {
  if (!value) return fallback
  return enumLabels[value] ?? value
}

export function formatDateVi(value?: string | null, fallback = 'Chưa xác định') {
  if (!value) return fallback
  const datePart = value.slice(0, 10)
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(datePart)
  if (match) return `${match[3]}/${match[2]}/${match[1]}`

  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  }).format(parsed)
}

export function formatMonthVi(value?: string | null, fallback = 'Chưa xác định') {
  if (!value) return fallback
  const match = /^(\d{4})-(\d{2})/.exec(value)
  if (match) return `Tháng ${match[2]}/${match[1]}`
  return formatDateVi(value, fallback)
}

export function formatDateTimeVi(value?: string | null, fallback = 'Chưa xác định') {
  if (!value) return fallback
  const parsed = new Date(value)
  if (Number.isNaN(parsed.getTime())) return value
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
  }).format(parsed)
}

