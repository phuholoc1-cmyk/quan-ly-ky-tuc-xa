import { api } from '@/services/api'

export type TransferStatus = 'PENDING' | 'APPROVED' | 'REJECTED'
export type ReturnStatus = 'PENDING' | 'DEBT_PENDING' | 'COMPLETED' | 'REJECTED'
export type ViolationStatus = 'RECORDED' | 'APPEALED' | 'RESOLVED'
export type ViolationType = 'DISCIPLINE' | 'PROPERTY_DAMAGE' | 'SAFETY' | 'NOISE' | 'OTHER'

type Page<T> = { content: T[]; totalElements: number }

export type TransferRequest = {
  id: string; requestCode: string; userId: string; studentCode?: string; studentName: string
  fromAssignmentId: string; fromRoomNumber: string; requestedRoomId?: string; requestedRoomNumber?: string
  targetBedId?: string; targetRoomNumber?: string; targetBedNumber?: string; newAssignmentId?: string
  reason: string; status: TransferStatus; reviewNote?: string; reviewedByName?: string
  reviewedAt?: string; createdAt: string
}

export type ReturnRequest = {
  id: string; requestCode: string; userId: string; studentCode?: string; studentName: string
  assignmentId: string; roomNumber: string; contractId: string; contractCode: string
  requestedReturnDate: string; reason?: string; status: ReturnStatus; inspectionNote?: string
  additionalCharge: number; chargeInvoiceId?: string; outstandingDebt: number; reviewNote?: string
  reviewedByName?: string; reviewedAt?: string; completedAt?: string; createdAt: string
}

export type Violation = {
  id: string; violationCode: string; userId: string; studentCode?: string; studentName: string
  violationType: ViolationType; description: string; evidenceUrl?: string; fineAmount: number
  invoiceId?: string; invoiceCode?: string; occurredAt: string; recordedByName: string
  status: ViolationStatus; appealReason?: string; resolutionNote?: string; resolvedByName?: string
  resolvedAt?: string; createdAt: string
}

export type Notification = {
  id: string; title: string; content: string; notificationType: string; referenceId?: string
  read: boolean; readAt?: string; emailDeliveryStatus?: string; createdAt: string
}

export const operationsService = {
  async myTransfers() {
    const { data } = await api.get<{ data: TransferRequest[] }>('/transfers/my')
    return data.data
  },
  async transfers(status = '') {
    const { data } = await api.get<{ data: Page<TransferRequest> }>('/transfers', { params: { status: status || undefined, size: 200, sort: 'createdAt,desc' } })
    return data.data.content
  },
  async createTransfer(payload: { requestedRoomId?: string; reason: string }) {
    const { data } = await api.post<{ data: TransferRequest }>('/transfers', payload)
    return data.data
  },
  async reviewTransfer(id: string, payload: { approved: boolean; targetBedId?: string; reviewNote?: string }) {
    const { data } = await api.patch<{ data: TransferRequest }>(`/transfers/${id}/review`, payload)
    return data.data
  },
  async myReturns() {
    const { data } = await api.get<{ data: ReturnRequest[] }>('/returns/my')
    return data.data
  },
  async returns(status = '') {
    const { data } = await api.get<{ data: Page<ReturnRequest> }>('/returns', { params: { status: status || undefined, size: 200, sort: 'createdAt,desc' } })
    return data.data.content
  },
  async createReturn(payload: { requestedReturnDate: string; reason?: string }) {
    const { data } = await api.post<{ data: ReturnRequest }>('/returns', payload)
    return data.data
  },
  async reviewReturn(id: string, payload: { approved: boolean; inspectionNote?: string; additionalCharge?: number; chargeInvoiceId?: string; reviewNote?: string }) {
    const { data } = await api.patch<{ data: ReturnRequest }>(`/returns/${id}/review`, payload)
    return data.data
  },
  async myViolations() {
    const { data } = await api.get<{ data: Violation[] }>('/violations/my')
    return data.data
  },
  async violations(status = '') {
    const { data } = await api.get<{ data: Page<Violation> }>('/violations', { params: { status: status || undefined, size: 200, sort: 'createdAt,desc' } })
    return data.data.content
  },
  async createViolation(payload: { userId: string; violationType: ViolationType; description: string; evidenceUrl?: string; fineAmount: number; occurredAt: string; invoiceId?: string }) {
    const { data } = await api.post<{ data: Violation }>('/violations', payload)
    return data.data
  },
  async appealViolation(id: string, reason: string) {
    const { data } = await api.patch<{ data: Violation }>(`/violations/${id}/appeal`, { reason })
    return data.data
  },
  async resolveViolation(id: string, resolutionNote: string) {
    const { data } = await api.patch<{ data: Violation }>(`/violations/${id}/resolve`, { resolutionNote })
    return data.data
  },
  async notifications() {
    const { data } = await api.get<{ data: Notification[] }>('/notifications')
    return data.data
  },
  async unreadCount() {
    const { data } = await api.get<{ data: number }>('/notifications/unread-count')
    return data.data
  },
  async markNotificationRead(id: string) {
    const { data } = await api.patch<{ data: Notification }>(`/notifications/${id}/read`)
    return data.data
  },
  async markAllNotificationsRead() {
    await api.patch('/notifications/read-all')
  },
}
