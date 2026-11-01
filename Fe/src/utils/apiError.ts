export interface UserFacingError {
  title: string
  message: string
  fields: Record<string, string>
  kind: 'input' | 'permission' | 'connection' | 'system' | 'conflict'
}

type ErrorRule = [message: string, fields?: string[]]

// Match existing API codes; these hints never modify request values.
const rules: Record<number, ErrorRule> = {
  400001: ['Thông tin gửi đi chưa hợp lệ. Hãy kiểm tra các mục đã nhập rồi thử lại.'],
  400002: ['Một số thông tin chưa đúng định dạng. Hãy kiểm tra lại trước khi gửi.'],
  400003: ['Một số thông tin chưa hợp lệ. Hãy kiểm tra các mục được đánh dấu.'],
  400004: ['Bạn còn thiếu thông tin bắt buộc. Hãy điền các mục có dấu sao.'],
  400005: ['Thông tin lọc hoặc thông tin đã chọn không còn phù hợp. Hãy chọn lại rồi thử.'],
  400006: ['Lựa chọn này không được hỗ trợ. Hãy chọn một mục trong danh sách.'],
  400007: ['Ngày chưa đúng định dạng. Hãy chọn lại ngày bằng lịch.'],
  400008: ['Thông tin đã chọn không hợp lệ. Hãy tải lại danh sách và chọn lại.'],
  400010: ['Thông tin đăng ký chưa khớp với hồ sơ của trường. Hãy đối chiếu mã sinh viên, họ tên, email và số điện thoại. Nếu hồ sơ trường chưa đúng, hãy liên hệ ban quản lý.', ['studentCode', 'fullName', 'email', 'phone']],
  400011: ['Các cột trong tệp chưa đúng mẫu. Hãy tải tệp mẫu mới, giữ nguyên hàng tiêu đề rồi nhập lại.', ['file']],
  400012: ['Tệp chưa có dữ liệu sinh viên hoặc không đọc được. Hãy kiểm tra nội dung và chọn lại tệp Excel hoặc CSV.', ['file']],
  400013: ['Ảnh chưa được chấp nhận. Hãy chọn ảnh JPG, PNG hoặc WEBP có dung lượng tối đa 5 MB.', ['image']],
  400020: ['Phòng đang bảo trì hoặc tạm ngưng sử dụng. Hãy chọn phòng khác hoặc chờ ban quản lý mở lại phòng.', ['roomId']],
  400021: ['Phòng đã đạt sức chứa cho phép. Hãy chọn phòng khác còn chỗ.', ['roomId', 'capacity']],
  400022: ['Đối tượng phòng chưa phù hợp với sinh viên hoặc quy định của tòa nhà. Hãy kiểm tra giới tính và chọn phòng phù hợp.', ['genderType', 'roomId']],
  400023: ['Sức chứa mới không được nhỏ hơn số người đang ở. Hãy nhập sức chứa phù hợp.', ['capacity']],
  400024: ['Giường này hiện không còn sẵn sàng để phân. Hãy tải lại danh sách và chọn giường khác.', ['bedId']],
  400025: ['Bạn cần mở lại phòng trước khi kích hoạt giường vì phòng đang bảo trì hoặc tạm ngưng.'],
  400026: ['Ngày kết thúc bảng giá phải sau ngày bắt đầu. Hãy kiểm tra lại hai mốc ngày.', ['effectiveFrom', 'effectiveTo']],
  400030: ['Hồ sơ đã thay đổi trạng thái nên không thể thực hiện thao tác này. Hãy tải lại danh sách để xem trạng thái mới.'],
  400031: ['Bạn cần nhập lý do từ chối để sinh viên biết thông tin cần bổ sung.', ['rejectionReason']],
  400032: ['Thời gian phân phòng chưa hợp lệ. Ngày kết thúc phải phù hợp với ngày bắt đầu và thời gian đăng ký.', ['startDate', 'endDate']],
  400033: ['Thời hạn hợp đồng chưa hợp lệ. Ngày kết thúc phải sau ngày bắt đầu; khi gia hạn, ngày mới phải sau ngày kết thúc hiện tại.', ['startDate', 'endDate', 'newEndDate']],
  400034: ['Trạng thái hợp đồng hiện tại không cho phép thao tác này. Hãy tải lại hợp đồng và kiểm tra trạng thái trước khi tiếp tục.'],
  400035: ['Thời gian đăng ký chưa hợp lệ. Hãy kiểm tra ngày nhận phòng và bảo đảm ngày kết thúc sau ngày nhận phòng.', ['preferredStartDate', 'preferredEndDate']],
  400040: ['Kỳ tính tiền cần bắt đầu vào ngày đầu tháng. Hãy chọn ngày 01 của tháng cần tính.', ['billingPeriod']],
  400041: ['Chỉ số mới chưa hợp lệ. Hãy nhập số không âm và không nhỏ hơn chỉ số cũ. Chỉ chọn công tơ đã đặt lại khi công tơ thực sự được thay hoặc đặt lại.', ['currentValue']],
  400042: ['Hóa đơn đã thanh toán hoặc đã hủy nên không thể cập nhật hay thu thêm tiền. Hãy mở lại lịch sử để kiểm tra.'],
  400043: ['Số tiền thanh toán phải lớn hơn 0. Hãy nhập lại số tiền thực nhận.', ['amount']],
  400044: ['Chưa xác minh được kết quả thanh toán từ VNPay. Hãy kiểm tra lịch sử giao dịch trước khi thanh toán lại.'],
  400045: ['Thanh toán VNPay hiện chưa sẵn sàng. Bạn có thể thanh toán trực tiếp hoặc liên hệ ban quản lý để được hỗ trợ.'],
  400046: ['Chỉ số này đã được dùng để lập hóa đơn hoặc đã có lần ghi mới hơn. Hãy kiểm tra kỳ ghi trước khi chỉnh sửa.'],
  400050: ['Tệp đính kèm chưa được chấp nhận. Hãy chọn JPG, PNG hoặc PDF có dung lượng tối đa 5 MB.', ['file']],
  400051: ['Yêu cầu đã thay đổi trạng thái. Hãy tải lại và chọn thao tác phù hợp với trạng thái mới.'],
  400052: ['Đơn chuyển phòng không còn ở trạng thái cho phép xử lý. Hãy tải lại danh sách để kiểm tra.'],
  400053: ['Chưa thể xử lý đơn trả phòng theo lựa chọn này. Hãy kiểm tra trạng thái đơn, kết quả kiểm tra phòng và công nợ.'],
  400054: ['Biên bản đã thay đổi trạng thái. Hãy tải lại trước khi khiếu nại hoặc ghi kết quả xử lý.'],
  400055: ['Khoảng thời gian chưa hợp lệ. Ngày bắt đầu không được sau ngày kết thúc và phạm vi tra cứu không vượt quá 5 năm.', ['from', 'to']],
  401001: ['Email hoặc mật khẩu chưa đúng. Hãy kiểm tra lại thông tin đăng nhập; bạn có thể dùng chức năng quên mật khẩu.', ['email', 'password']],
  401002: ['Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại để tiếp tục.'],
  401003: ['Phiên đăng nhập không còn hiệu lực. Hãy đăng nhập lại để tiếp tục.'],
  401004: ['Liên kết hoặc phiên xác thực không còn hợp lệ. Hãy yêu cầu liên kết mới hoặc đăng nhập lại.'],
  401005: ['Bạn cần đăng nhập trước khi thực hiện thao tác này.'],
  401006: ['Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại để tiếp tục.'],
  401007: ['Không thể khôi phục phiên đăng nhập. Hãy đăng nhập lại để tiếp tục.'],
  403001: ['Tài khoản của bạn không được phép thực hiện thao tác này hoặc xem dữ liệu này. Hãy liên hệ ban quản lý nếu cần hỗ trợ.'],
  403002: ['Tài khoản đang bị khóa hoặc tạm ngưng. Hãy liên hệ ban quản lý để kiểm tra và mở lại tài khoản.'],
  403003: ['Tài khoản chưa được kích hoạt. Hãy mở email xác minh và bấm liên kết kích hoạt trước khi đăng nhập.'],
  403010: ['Mã sinh viên chưa có trong danh sách được phép đăng ký ký túc xá. Hãy kiểm tra mã hoặc liên hệ ban quản lý để bổ sung hồ sơ.', ['studentCode']],
  403011: ['Hồ sơ sinh viên đang bị tạm ngưng đăng ký. Hãy liên hệ ban quản lý để kiểm tra trạng thái hồ sơ.'],
  404001: ['Không tìm thấy tài khoản cần xử lý. Hãy tải lại danh sách hoặc liên hệ ban quản lý.'],
  404002: ['Thông tin cần xử lý không còn tồn tại. Hãy tải lại danh sách và chọn lại.'],
  404003: ['Không tìm thấy phiên đăng nhập. Hãy đăng nhập lại để tiếp tục.'],
  404004: ['Chức năng này hiện chưa truy cập được. Hãy thử tải lại trang; nếu vẫn lỗi, hãy liên hệ ban quản lý.'],
  404010: ['Không tìm thấy mã sinh viên trong hồ sơ của trường. Hãy kiểm tra mã hoặc liên hệ ban quản lý để bổ sung hồ sơ.', ['studentCode']],
  404020: ['Tòa nhà đã chọn không còn tồn tại. Hãy tải lại danh sách và chọn tòa nhà khác.'],
  404021: ['Tầng đã chọn không còn tồn tại. Hãy chọn lại tòa nhà và tầng.'],
  404022: ['Phòng đã chọn không còn tồn tại. Hãy tải lại danh sách và chọn phòng khác.'],
  404023: ['Giường đã chọn không còn tồn tại. Hãy tải lại danh sách giường của phòng.'],
  404024: ['Không tìm thấy bảng giá phù hợp. Hãy kiểm tra hoặc bổ sung bảng giá có hiệu lực cho loại phòng này.'],
  404030: ['Hồ sơ đăng ký không còn tồn tại hoặc không thuộc tài khoản của bạn. Hãy tải lại danh sách.'],
  404031: ['Không tìm thấy thông tin phân phòng cần xử lý. Hãy kiểm tra sinh viên đã được phân giường chưa.'],
  404032: ['Không tìm thấy hợp đồng cần xử lý. Hãy kiểm tra hợp đồng của sinh viên trong danh sách.'],
  404040: ['Không tìm thấy công tơ. Hãy kiểm tra phòng đã có công tơ phù hợp chưa và chọn lại.'],
  404041: ['Chưa tìm thấy đơn giá có hiệu lực cho kỳ tính tiền này. Hãy kiểm tra ngày áp dụng và bổ sung đơn giá trước khi lập hóa đơn.'],
  404042: ['Không tìm thấy hóa đơn cần xử lý. Hãy tải lại danh sách hóa đơn và chọn lại.'],
  404043: ['Chưa tìm thấy giao dịch thanh toán. Hãy kiểm tra lại lịch sử; không gửi lại thanh toán ngay nếu tài khoản ngân hàng đã bị trừ tiền.'],
  404050: ['Loại yêu cầu đã chọn không còn được hỗ trợ. Hãy tải lại danh sách và chọn loại yêu cầu khác.', ['requestTypeCode']],
  404051: ['Không tìm thấy yêu cầu cần xử lý. Hãy tải lại danh sách yêu cầu.'],
  404052: ['Tệp đính kèm không còn tồn tại hoặc bạn không được phép tải tệp này. Hãy kiểm tra lại yêu cầu.'],
  404053: ['Không tìm thấy đơn chuyển phòng cần xử lý. Hãy tải lại danh sách.'],
  404054: ['Không tìm thấy đơn trả phòng cần xử lý. Hãy tải lại danh sách.'],
  404055: ['Không tìm thấy biên bản vi phạm cần xử lý. Hãy tải lại danh sách.'],
  404056: ['Thông báo không còn tồn tại. Hãy tải lại danh sách thông báo.'],
  405001: ['Thao tác này hiện chưa được hỗ trợ. Hãy tải lại trang; nếu vẫn lỗi, hãy liên hệ ban quản lý.'],
  409001: ['Tên đăng nhập đã được sử dụng. Hãy chọn tên khác.', ['username']],
  409002: ['Email này đã có tài khoản. Hãy đăng nhập hoặc dùng chức năng quên mật khẩu.', ['email']],
  409003: ['Thông tin này đã có trong hệ thống. Hãy kiểm tra danh sách trước khi tạo thêm.'],
  409004: ['Thông tin bị trùng hoặc không phù hợp với dữ liệu hiện tại. Hãy tải lại danh sách và kiểm tra trước khi lưu.'],
  409005: ['Một thông tin liên quan không còn tồn tại. Hãy tải lại danh sách và chọn lại.'],
  409010: ['Mã sinh viên này đã có tài khoản ký túc xá. Hãy đăng nhập hoặc dùng chức năng quên mật khẩu.', ['studentCode']],
  409020: ['Mã tòa nhà này đã được sử dụng. Hãy nhập một mã khác.', ['code']],
  409021: ['Tòa nhà vẫn còn tầng nên chưa thể xóa. Hãy kiểm tra và xử lý các tầng trước.'],
  409022: ['Số tầng này đã có trong tòa nhà. Hãy nhập số tầng khác.', ['floorNumber']],
  409023: ['Tầng vẫn còn phòng nên chưa thể xóa. Hãy kiểm tra và xử lý các phòng trước.'],
  409024: ['Số phòng này đã có trong tầng đang chọn. Hãy nhập số phòng khác.', ['roomNumber']],
  409025: ['Phòng vẫn còn giường nên chưa thể xóa. Hãy kiểm tra và xử lý các giường trước.'],
  409026: ['Số giường này đã có trong phòng. Hãy nhập số giường khác.', ['bedNumber']],
  409027: ['Giường đang có sinh viên ở nên chưa thể thực hiện thao tác này. Hãy kiểm tra phân phòng và hợp đồng trước.'],
  409030: ['Bạn đang có một hồ sơ nội trú được xử lý. Hãy xem tiến trình hiện tại hoặc hủy hồ sơ cũ trước khi gửi hồ sơ mới.'],
  409031: ['Hiện chưa còn giường phù hợp với nhu cầu đăng ký. Hãy kiểm tra loại phòng, đối tượng phòng hoặc chọn lại sau.', ['roomId', 'bedId']],
  409032: ['Sinh viên hoặc giường đã được phân phòng. Hãy tải lại danh sách để kiểm tra trước khi phân tiếp.', ['bedId']],
  409033: ['Hồ sơ này đã được phân phòng. Hãy kiểm tra phân phòng hiện tại thay vì tạo thêm.'],
  409034: ['Sinh viên đã có hợp đồng đang hiệu lực. Hãy kiểm tra hợp đồng hiện tại trước khi tạo hoặc kích hoạt hợp đồng khác.'],
  409035: ['Lần phân phòng này đã có hợp đồng. Hãy mở hợp đồng đó để tiếp tục xử lý.', ['assignmentId']],
  409036: ['Cần thanh lý hợp đồng đang hiệu lực trước khi kết thúc phân phòng. Hãy xử lý tại mục hợp đồng.'],
  409040: ['Mã công tơ bị trùng hoặc phòng đã có công tơ cùng loại đang hoạt động. Hãy kiểm tra mã, phòng và loại dịch vụ.', ['meterCode', 'roomId', 'utilityType']],
  409041: ['Công tơ đã được ghi chỉ số trong kỳ này. Hãy mở lần ghi hiện tại để sửa nếu còn được phép.', ['billingPeriod']],
  409042: ['Hợp đồng đã có hóa đơn trong kỳ này. Hãy kiểm tra hóa đơn hiện tại hoặc chọn kỳ khác.', ['billingPeriod', 'contractId']],
  409043: ['Số tiền nhập lớn hơn số tiền còn phải thu. Hãy kiểm tra công nợ mới nhất và nhập lại.', ['amount']],
  409044: ['Yêu cầu thanh toán này đã được dùng cho giao dịch khác. Hãy kiểm tra lịch sử thanh toán trước khi tiếp tục.'],
  409050: ['Bạn đã có đơn chuyển phòng đang chờ xử lý. Hãy theo dõi đơn hiện tại thay vì gửi thêm.'],
  409051: ['Bạn đã có đơn trả phòng đang được xử lý. Hãy theo dõi đơn hiện tại thay vì gửi thêm.'],
  415001: ['Định dạng tệp hoặc nội dung gửi lên chưa được hỗ trợ. Hãy chọn lại theo hướng dẫn của biểu mẫu.'],
  429001: ['Bạn đang thao tác liên tục. Hãy chờ một lát rồi thử lại.'],
  429002: ['Đã thử đăng nhập quá nhiều lần. Hãy chờ một lát rồi kiểm tra lại email và mật khẩu.'],
  500009: ['Chưa lưu được ảnh phòng. Hãy giữ ảnh đã chọn và thử lại sau; nếu vẫn lỗi, hãy liên hệ ban quản lý.'],
}

export const fieldLabels: Record<string, string> = {
  studentCode: 'Mã sinh viên', fullName: 'Họ và tên', email: 'Email', phone: 'Số điện thoại',
  username: 'Tên đăng nhập', password: 'Mật khẩu', confirmPassword: 'Xác nhận mật khẩu',
  newPassword: 'Mật khẩu mới',
  code: 'Mã tòa nhà', name: 'Tên', address: 'Địa chỉ', description: 'Nội dung chi tiết',
  title: 'Tiêu đề', floorNumber: 'Số tầng', totalFloors: 'Số tầng', roomNumber: 'Số phòng',
  bedNumber: 'Số giường', capacity: 'Sức chứa', areaSqm: 'Diện tích', roomType: 'Loại phòng',
  requestedRoomType: 'Loại phòng', genderType: 'Đối tượng phòng', requestedGenderType: 'Đối tượng phòng',
  buildingId: 'Tòa nhà', floorId: 'Tầng', roomId: 'Phòng', requestedRoomId: 'Phòng mong muốn',
  bedId: 'Giường', targetBedId: 'Giường đích', assignmentId: 'Phân phòng', contractId: 'Hợp đồng',
  invoiceId: 'Hóa đơn', userId: 'Sinh viên', pricePolicyId: 'Bảng giá', deposit: 'Tiền đặt cọc',
  pricePerMonth: 'Giá phòng', meterId: 'Công tơ', meterCode: 'Mã công tơ', unit: 'Đơn vị đo',
  utilityType: 'Loại dịch vụ', currentValue: 'Chỉ số mới', billingPeriod: 'Kỳ tính tiền',
  amount: 'Số tiền', unitPrice: 'Đơn giá', serviceFee: 'Phí dịch vụ', discount: 'Giảm trừ',
  fineAmount: 'Tiền phạt', additionalCharge: 'Phụ thu', chargeInvoiceId: 'Hóa đơn phụ thu',
  startDate: 'Ngày bắt đầu', endDate: 'Ngày kết thúc', newEndDate: 'Ngày kết thúc mới',
  preferredStartDate: 'Ngày nhận phòng', preferredEndDate: 'Ngày kết thúc dự kiến',
  effectiveFrom: 'Hiệu lực từ', effectiveTo: 'Hiệu lực đến', dueDate: 'Hạn thanh toán',
  from: 'Từ ngày', to: 'Đến ngày', requestedReturnDate: 'Ngày trả phòng', occurredAt: 'Thời điểm xảy ra',
  reason: 'Lý do', rejectionReason: 'Lý do từ chối', reviewNote: 'Phản hồi', inspectionNote: 'Biên bản kiểm tra',
  resolutionNote: 'Kết quả xử lý', evidenceUrl: 'Liên kết bằng chứng', requestTypeCode: 'Loại yêu cầu',
  priority: 'Mức độ', status: 'Trạng thái', decision: 'Quyết định', file: 'Tệp đính kèm',
  image: 'Ảnh phòng', violationType: 'Loại vi phạm',
}

function validationMessage(field: string, message: string): string {
  const label = fieldLabels[field] || 'Thông tin này'
  if (/not(?:\s+be)?[\s_-]?(?:blank|null|empty)|required|bắt buộc|không được (để )?trống/i.test(message)) return `Vui lòng nhập hoặc chọn ${label.toLocaleLowerCase('vi-VN')}.`
  if (/email/i.test(message) || field === 'email') return 'Email chưa đúng định dạng. Ví dụ: sinhvien@truong.edu.vn.'
  const size = /(?:between|từ)\s+(\d+)\s+(?:and|đến)\s+(\d+)/i.exec(message)
  if (size && /size|length|ký tự|độ dài/i.test(message)) return `${label} cần từ ${size[1]} đến ${size[2]} ký tự.`
  const minimum = /(?:greater than or equal to|at least|tối thiểu|ít nhất)\s+(\d+(?:\.\d+)?)/i.exec(message)
  if (minimum) return `${label} cần ${/size|length|ký tự|password/i.test(message + field) ? 'ít nhất ' + minimum[1] + ' ký tự' : 'lớn hơn hoặc bằng ' + minimum[1]}.`
  const maximum = /(?:less than or equal to|at most|tối đa)\s+(\d+(?:\.\d+)?)/i.exec(message)
  if (maximum) return `${label} không được vượt quá ${maximum[1]}.`
  if (/positive or zero|không âm/i.test(message)) return `${label} không được nhỏ hơn 0.`
  if (/positive|greater than 0/i.test(message)) return `${label} phải lớn hơn 0.`
  if (field === 'phone') return 'Số điện thoại chưa hợp lệ. Hãy nhập đủ số và giữ số 0 ở đầu.'
  return `${label} chưa hợp lệ. Hãy kiểm tra định dạng và giới hạn của mục này.`
}

function validationFields(payload: Record<string, unknown>, raw: string): Record<string, string> {
  const fields: Record<string, string> = {}
  const add = (path: string, message: unknown) => {
    const field = path.split('.').at(-1) || path
    if (fieldLabels[field]) fields[field] = validationMessage(field, String(message ?? ''))
  }
  const error = payload.error as Record<string, unknown> | undefined
  for (const source of [payload.fieldErrors, payload.errors, error?.fieldErrors, error?.errors]) {
    if (Array.isArray(source)) {
      for (const item of source) if (item && typeof item === 'object' && typeof item.field === 'string') add(item.field, item.message || item.defaultMessage)
    } else if (source && typeof source === 'object') {
      for (const [key, value] of Object.entries(source)) add(key, Array.isArray(value) ? value[0] : value)
    }
  }
  const match = /(?:^|[;\n])\s*(?:[\w]+\.)*([\w]+)\s*:\s*([^;\n]+)/.exec(raw)
  if (match) add(match[1], match[2])
  const quoted = /(?:trường|tham số)\s*['"]([^'"]+)['"]/i.exec(raw)
  if (quoted) add(quoted[1], raw)
  return fields
}

export function describeApiError(cause: unknown, fallback = 'Chưa thực hiện được thao tác. Hãy thử lại sau.'): UserFacingError {
  const candidate = (cause || {}) as { code?: string; response?: { status?: number; data?: unknown } }
  const status = candidate.response?.status
  const payload = candidate.response?.data && typeof candidate.response.data === 'object'
    ? candidate.response.data as Record<string, unknown> : {}
  const error = payload.error as { code?: unknown; message?: unknown } | undefined
  const code = Number(error?.code ?? payload.code)
  const raw = String(error?.message ?? payload.message ?? '')
  const rule = rules[code]
  let message = rule?.[0] || fallback
  let kind: UserFacingError['kind'] = 'input'
  let fields: Record<string, string> = {}

  if (candidate.code === 'ECONNABORTED' || candidate.code === 'ETIMEDOUT') {
    kind = 'connection'
    message = 'Máy chủ phản hồi chậm. Hãy kiểm tra kết quả trong danh sách hoặc lịch sử trước khi gửi lại, nhất là khi thanh toán.'
  } else if (!candidate.response && candidate.code === 'ERR_NETWORK') {
    kind = 'connection'
    message = 'Không kết nối được với hệ thống. Hãy kiểm tra kết nối mạng rồi thử lại. Nếu vừa thanh toán, hãy kiểm tra lịch sử trước khi gửi lại.'
  } else if ((status && status >= 500) || (code >= 500000 && !rule)) {
    kind = 'system'
    message = 'Hệ thống đang gặp sự cố nên chưa hoàn tất yêu cầu. Hãy thử lại sau. Nếu vừa thanh toán, hãy kiểm tra lịch sử giao dịch trước khi gửi lại.'
  } else if (status === 413) {
    message = 'Tệp quá lớn. Hãy chọn tệp có dung lượng tối đa 5 MB.'
    fields.file = message
  } else if (rule) {
    for (const field of rule[1] || []) {
      fields[field] = code === 400010
        ? 'Thông tin này cần trùng khớp với hồ sơ do trường cung cấp.'
        : (rule[1] || []).length > 1
          ? 'Hãy đối chiếu mục này theo hướng dẫn phía trên.'
          : message
    }
  }

  if ([400002, 400003, 400004, 400005, 400006].includes(code) || status === 422) {
    const validation = validationFields(payload, raw)
    if (Object.keys(validation).length) {
      fields = validation
      message = Object.values(validation).join(' ')
    }
  }
  if (status === 401 && !rule) message = 'Phiên đăng nhập đã hết hạn. Hãy đăng nhập lại để tiếp tục.'
  if (status === 403 || (code >= 403000 && code < 404000)) {
    kind = 'permission'
    if (!rule) message = 'Tài khoản của bạn không được phép thực hiện thao tác này. Hãy liên hệ ban quản lý nếu cần hỗ trợ.'
  }
  if (status === 404 || (code >= 404000 && code < 405000)) {
    kind = 'conflict'
    if (!rule) message = 'Không tìm thấy thông tin cần xử lý. Dữ liệu có thể đã thay đổi; hãy tải lại danh sách và chọn lại.'
  }
  if (status === 409) kind = 'conflict'
  if (status === 429 && !rule) message = 'Bạn đang thao tác liên tục. Hãy chờ một lát rồi thử lại.'
  return { title: kind === 'system' || kind === 'connection' ? 'Chưa thể kết nối hoặc xử lý' : 'Chưa thực hiện được thao tác', message, fields, kind }
}

export function apiErrorMessage(cause: unknown, fallback?: string) {
  return describeApiError(cause, fallback).message
}
