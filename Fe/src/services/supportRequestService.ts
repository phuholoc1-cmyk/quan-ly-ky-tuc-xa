import { api } from '@/services/api'

export type RequestStatus = 'PENDING' | 'PROCESSING' | 'RESOLVED' | 'REJECTED'
export type RequestPriority = 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT'
export type RequestType = { id: string; code: string; name: string; description?: string }
export type RequestAttachment = {
  id: string; originalName: string; contentType: string; fileSize: number; downloadUrl: string; createdAt: string
}
export type SupportRequest = {
  id: string; requestCode: string; userId: string; studentCode?: string; studentName: string
  requestTypeCode: string; requestTypeName: string; title: string; description: string
  priority: RequestPriority; status: RequestStatus; assignedToId?: string; assignedToName?: string
  resolutionNote?: string; assignedAt?: string; resolvedAt?: string; createdAt: string
  attachments: RequestAttachment[]
}
type Page<T> = { content: T[]; totalElements: number }

export const supportRequestService = {
  async types() {
    const { data } = await api.get<{ data: RequestType[] }>('/requests/types')
    return data.data
  },
  async mine() {
    const { data } = await api.get<{ data: SupportRequest[] }>('/requests/my')
    return data.data
  },
  async all(params: { status?: string; priority?: string; keyword?: string } = {}) {
    const { data } = await api.get<{ data: Page<SupportRequest> }>('/requests', { params: { ...params, size: 200, sort: 'createdAt,desc' } })
    return data.data.content
  },
  async create(payload: { requestTypeCode: string; title: string; description: string; priority: RequestPriority }) {
    const { data } = await api.post<{ data: SupportRequest }>('/requests', payload)
    return data.data
  },
  async process(id: string, payload: { status: RequestStatus; resolutionNote?: string }) {
    const { data } = await api.patch<{ data: SupportRequest }>(`/requests/${id}/process`, payload)
    return data.data
  },
  async reopen(id: string) {
    const { data } = await api.patch<{ data: SupportRequest }>(`/requests/${id}/reopen`)
    return data.data
  },
  async upload(id: string, file: File) {
    const body = new FormData()
    body.append('file', file)
    const { data } = await api.post<{ data: RequestAttachment }>(`/requests/${id}/attachments`, body, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return data.data
  },
  async download(attachment: RequestAttachment) {
    const { data } = await api.get(`/requests/attachments/${attachment.id}`, { responseType: 'blob' })
    const url = URL.createObjectURL(data)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = attachment.originalName
    anchor.click()
    URL.revokeObjectURL(url)
  },
}
