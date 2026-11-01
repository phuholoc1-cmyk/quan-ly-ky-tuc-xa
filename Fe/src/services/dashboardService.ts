import { api } from '@/services/api'

export type ReportType = 'RESIDENTS' | 'CONTRACTS' | 'FINANCE' | 'OPERATIONS'
export type DashboardData = {
  from: string; to: string; buildingId?: string; generatedAt: string
  staff: { activeResidents: number; totalRooms: number; availableRooms: number; totalBeds: number; availableBeds: number; occupancyRate: number; pendingRegistrations: number; unpaidInvoices: number; overdueInvoices: number; outstandingDebt: number; openIncidents: number; violationCount: number }
  admin?: { totalAccounts: number; activeAccounts: number; lockedAccounts: number; adminAccounts: number; staffAccounts: number; studentAccounts: number; auditEvents: number }
  buildings: Array<{ buildingId: string; buildingCode: string; buildingName: string; totalBeds: number; occupiedBeds: number; availableBeds: number; occupancyRate: number }>
  monthlyFinance: Array<{ month: string; billed: number; collected: number; outstanding: number }>
  violations: Array<{ key: string; label: string; count: number }>
  audits: Array<{ key: string; label: string; count: number }>
}
export type ReportTable = { type: ReportType; from: string; to: string; buildingId?: string; columns: Array<{ key: string; label: string }>; rows: Array<Record<string, unknown>>; totalRows: number }
type Filters = { from: string; to: string; buildingId?: string }

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url; anchor.download = filename; anchor.click(); URL.revokeObjectURL(url)
}

export const dashboardService = {
  async dashboard(filters: Filters) { const { data } = await api.get<{ data: DashboardData }>('/reports/dashboard', { params: filters }); return data.data },
  async report(type: ReportType, filters: Filters) { const { data } = await api.get<{ data: ReportTable }>(`/reports/${type}`, { params: filters }); return data.data },
  async exportCsv(type: ReportType, filters: Filters) {
    const response = await api.get(`/reports/${type}/export`, { params: filters, responseType: 'blob' })
    downloadBlob(response.data, `bao-cao-${type.toLowerCase()}-${new Date().toISOString().slice(0, 10)}.csv`)
  },
  async exportExcel(report: ReportTable) {
    const { default: ExcelJS } = await import('exceljs')
    const workbook = new ExcelJS.Workbook(); workbook.creator = 'KTX UET'
    const sheet = workbook.addWorksheet('Báo cáo')
    sheet.columns = report.columns.map((column) => ({ header: column.label, key: column.key, width: Math.max(15, column.label.length + 5) }))
    report.rows.forEach((row) => sheet.addRow(row))
    const header = sheet.getRow(1); header.height = 28; header.font = { bold: true, color: { argb: 'FFFFFFFF' } }; header.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF0F766E' } }; header.alignment = { vertical: 'middle', horizontal: 'center' }
    sheet.views = [{ state: 'frozen', ySplit: 1 }]
    if (report.columns.length) sheet.autoFilter = { from: { row: 1, column: 1 }, to: { row: 1, column: report.columns.length } }
    sheet.eachRow((row, index) => { if (index > 1) row.alignment = { vertical: 'middle' }; row.eachCell((cell) => { cell.border = { bottom: { style: 'hair', color: { argb: 'FFD5E3E1' } } } }) })
    const buffer = await workbook.xlsx.writeBuffer()
    downloadBlob(new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }), `bao-cao-${report.type.toLowerCase()}-${new Date().toISOString().slice(0, 10)}.xlsx`)
  },
}
