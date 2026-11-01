import { api } from '@/services/api'

export type AuditLogItem = {
  id: string
  userId?: string
  username: string
  email?: string
  action: string
  entityType?: string
  entityId?: string
  ipAddress?: string
  userAgent?: string
  createdAt: string
}

export type AuditLogPage = {
  content: AuditLogItem[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
}

export type AuditFilters = {
  keyword?: string
  action?: string
  from?: string
  to?: string
  page?: number
  size?: number
  sort?: string
}

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  anchor.click()
  URL.revokeObjectURL(url)
}

export const auditLogService = {
  async search(filters: AuditFilters) {
    const { data } = await api.get<{ data: AuditLogPage }>('/audit-logs', { params: filters })
    return data.data
  },
  async actions() {
    const { data } = await api.get<{ data: string[] }>('/audit-logs/actions')
    return data.data
  },
  async exportCsv(filters: Omit<AuditFilters, 'page' | 'size' | 'sort'>) {
    const response = await api.get('/audit-logs/export', { params: filters, responseType: 'blob' })
    downloadBlob(response.data, `nhat-ky-he-thong-${new Date().toISOString().slice(0, 10)}.csv`)
  },
}
