<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseBarChart from '@/components/charts/BaseBarChart.vue'
import BaseDonutChart from '@/components/charts/BaseDonutChart.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import BaseCard from '@/components/base/BaseCard.vue'
import BaseDataTable from '@/components/base/BaseDataTable.vue'
import BaseInput from '@/components/base/BaseInput.vue'
import BaseLabel from '@/components/base/BaseLabel.vue'
import BaseSelect from '@/components/base/BaseSelect.vue'
import { useAuthStore } from '@/stores/auth'
import { useToast } from '@/composables/useToast'
import { useGsap } from '@/composables/useGsap'
import { apiErrorMessage } from '@/utils/apiError'
import { enumLabel, formatDateTimeVi, formatDateVi, formatMonthVi } from '@/utils/display'
import { facilityService, type Building } from '@/services/facilityService'
import { dashboardService, type DashboardData, type ReportTable, type ReportType } from '@/services/dashboardService'

const auth = useAuthStore()
const toast = useToast()
const { reveal } = useGsap()

const content = ref<HTMLElement | null>(null)
const loading = ref(true)
const exporting = ref(false)
const dashboard = ref<DashboardData | null>(null)
const report = ref<ReportTable | null>(null)
const buildings = ref<Building[]>([])

// Các mốc thời gian bộ lọc
const now = new Date()
const today = now.toISOString().slice(0, 10)
const sixMonthsAgo = new Date(now.getFullYear(), now.getMonth() - 5, 1).toISOString().slice(0, 10)
const filters = reactive({ from: sixMonthsAgo, to: today, buildingId: '' })
const activePreset = ref<'30days' | '3months' | '6months' | 'thisYear' | 'custom'>('6months')

// Điều hướng Tab chuyên đề
type TabKey = 'overview' | 'buildings' | 'finance' | 'admin' | 'reports'
const activeTab = ref<TabKey>('overview')

// Báo cáo chi tiết & Tìm kiếm, phân trang
const reportType = ref<ReportType>('RESIDENTS')
const reportSearch = ref('')
const reportPage = ref(1)
const reportPageSize = ref(15)

const isAdmin = computed(() => auth.role === 'ADMIN')
const reportTypes = [
  { value: 'RESIDENTS', label: 'Sinh viên đang nội trú' },
  { value: 'CONTRACTS', label: 'Hợp đồng theo ngày kết thúc' },
  { value: 'FINANCE', label: 'Hóa đơn và công nợ' },
  { value: 'OPERATIONS', label: 'Yêu cầu và vận hành' },
]

const buildingOptions = computed(() => [
  { value: '', label: 'Tất cả tòa nhà' },
  ...buildings.value.map((item) => ({ value: item.id, label: `${item.code} · ${item.name}` })),
])

// Bộ lọc Preset thời gian 1 chạm
function applyDatePreset(preset: '30days' | '3months' | '6months' | 'thisYear') {
  activePreset.value = preset
  const d = new Date()
  const endStr = d.toISOString().slice(0, 10)

  if (preset === '30days') {
    const start = new Date(d.getTime() - 30 * 24 * 60 * 60 * 1000)
    filters.from = start.toISOString().slice(0, 10)
    filters.to = endStr
  } else if (preset === '3months') {
    const start = new Date(d.getFullYear(), d.getMonth() - 2, 1)
    filters.from = start.toISOString().slice(0, 10)
    filters.to = endStr
  } else if (preset === '6months') {
    const start = new Date(d.getFullYear(), d.getMonth() - 5, 1)
    filters.from = start.toISOString().slice(0, 10)
    filters.to = endStr
  } else if (preset === 'thisYear') {
    filters.from = `${d.getFullYear()}-01-01`
    filters.to = endStr
  }

  loadDashboard()
}

// Charts computed
const financeChart = computed(() =>
  (dashboard.value?.monthlyFinance || []).map((item) => ({
    label: formatMonthVi(item.month),
    value: item.billed,
    secondaryValue: item.collected,
  })),
)

const occupancyChart = computed(() =>
  (dashboard.value?.buildings || []).map((item) => ({
    label: item.buildingCode,
    value: item.occupancyRate,
  })),
)

const violationChart = computed(() =>
  (dashboard.value?.violations || []).map((item) => ({
    label: item.label,
    value: item.count,
  })),
)

const violationDonutData = computed(() =>
  (dashboard.value?.violations || []).map((item) => ({
    label: item.label,
    value: item.count,
  })),
)

const auditChart = computed(() =>
  (dashboard.value?.audits || []).slice(0, 8).map((item) => ({
    label: item.label,
    value: item.count,
  })),
)

const accountRoleDonutData = computed(() => {
  if (!dashboard.value?.admin) return []
  return [
    { label: 'Quản trị viên', value: dashboard.value.admin.adminAccounts, color: '#f59e0b' },
    { label: 'Nhân viên', value: dashboard.value.admin.staffAccounts, color: '#0d9488' },
    { label: 'Sinh viên', value: dashboard.value.admin.studentAccounts, color: '#3b82f6' },
  ]
})

// Tính toán tổng tài chính kỳ này
const financeSummary = computed(() => {
  const mf = dashboard.value?.monthlyFinance || []
  const totalBilled = mf.reduce((sum, item) => sum + item.billed, 0)
  const totalCollected = mf.reduce((sum, item) => sum + item.collected, 0)
  const totalOutstanding = mf.reduce((sum, item) => sum + item.outstanding, 0)
  const collectionRate = totalBilled > 0 ? Math.round((totalCollected / totalBilled) * 100) : 0
  return { totalBilled, totalCollected, totalOutstanding, collectionRate }
})

function params() {
  return { from: filters.from, to: filters.to, buildingId: filters.buildingId || undefined }
}

function money(value?: number) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(value || 0)
}

function compactMoney(value: number) {
  return new Intl.NumberFormat('vi-VN', { notation: 'compact', maximumFractionDigits: 1 }).format(value) + ' đ'
}

function percent(value: number) {
  return `${new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 1 }).format(value)}%`
}

function displayCell(value: unknown, key: string) {
  if (value === null || value === undefined || value === '') return '—'
  if (['rental_price', 'deposit', 'total_amount', 'paid_amount', 'remaining_amount'].includes(key)) return money(Number(value))
  if (['start_date', 'end_date', 'due_date', 'billing_period'].includes(key)) return formatDateVi(String(value))
  if (key === 'created_at') return formatDateTimeVi(String(value))
  if (key === 'status') return enumLabel(String(value))
  if (key === 'operation_type')
    return ({ REQUEST: 'Yêu cầu', TRANSFER: 'Chuyển phòng', RETURN: 'Trả phòng', VIOLATION: 'Vi phạm' } as Record<string, string>)[String(value)] || String(value)
  return String(value)
}

// Lọc và phân trang cho Báo cáo chi tiết
const filteredReportRows = computed(() => {
  const all = report.value?.rows || []
  const kw = reportSearch.value.trim().toLowerCase()
  if (!kw) return all
  return all.filter((row) => {
    return Object.values(row).some((val) => String(val ?? '').toLowerCase().includes(kw))
  })
})

const totalReportPages = computed(() => Math.ceil(filteredReportRows.value.length / reportPageSize.value) || 1)

const paginatedReportRows = computed(() => {
  const start = (reportPage.value - 1) * reportPageSize.value
  return filteredReportRows.value.slice(start, start + reportPageSize.value)
})

watch(reportSearch, () => {
  reportPage.value = 1
})

async function loadReport() {
  try {
    report.value = await dashboardService.report(reportType.value, params())
    reportPage.value = 1
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không tải được báo cáo.'))
  }
}

async function loadDashboard() {
  if (filters.from > filters.to) {
    toast.warning('Ngày bắt đầu không được sau ngày kết thúc.')
    return
  }
  loading.value = true
  try {
    dashboard.value = await dashboardService.dashboard(params())
    await loadReport()
    await nextTick()
    if (content.value) reveal(content.value.querySelectorAll('[data-reveal]'))
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không tải được dữ liệu dashboard.'))
  } finally {
    loading.value = false
  }
}

async function changeReportType(value: string) {
  reportType.value = value as ReportType
  await loadReport()
}

async function exportCsv() {
  exporting.value = true
  try {
    await dashboardService.exportCsv(reportType.value, params())
    toast.success('Đã tải báo cáo CSV thành công.')
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể xuất CSV.'))
  } finally {
    exporting.value = false
  }
}

async function exportExcel() {
  if (!report.value) return
  exporting.value = true
  try {
    await dashboardService.exportExcel(report.value)
    toast.success('Đã xuất file Excel hoàn chỉnh.')
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể xuất Excel.'))
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  try {
    const result = await facilityService.getBuildings({ status: 'ACTIVE', size: 200 })
    buildings.value = result?.data?.content ?? []
  } catch {
    buildings.value = []
  }
  await loadDashboard()
})
</script>

<template>
  <AppLayout>
    <main ref="content" class="mx-auto w-full max-w-[1600px] p-4 sm:p-6 lg:p-8">
      <!-- HEADER CHÍNH -->
      <header class="mb-6 flex flex-col justify-between gap-4 border-b border-app-border pb-6 xl:flex-row xl:items-end">
        <div>
          <div class="flex items-center gap-3">
            <span class="flex h-11 w-11 items-center justify-center rounded-2xl bg-teal-500/15 text-teal-600 dark:text-teal-400">
              <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M3 3v18h18" />
                <path d="M18 17V9" />
                <path d="M13 17V5" />
                <path d="M8 17v-3" />
              </svg>
            </span>
            <div>
              <p class="font-mono text-xs font-bold uppercase tracking-wider text-teal-600 dark:text-teal-400">
                Hệ thống báo cáo quản trị nội trú
              </p>
              <h1 class="font-display text-2xl font-black tracking-tight text-app-ink sm:text-4xl">
                Trung tâm Thống kê &amp; Phân tích KTX
              </h1>
            </div>
          </div>
          <p class="mt-2 text-sm text-app-muted">
            Tổng hợp dữ liệu theo thời gian thực về sức chứa, cư dân, hợp đồng, tài chính và vận hành KTX.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2.5">
          <BaseBadge tone="success" class="flex items-center gap-1.5">
            <span class="h-2 w-2 rounded-full bg-emerald-500 animate-pulse" />
            PostgreSQL Realtime Cache
          </BaseBadge>
          <BaseButton variant="secondary" size="md" :loading="loading" @click="loadDashboard">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="23 4 23 10 17 10" />
              <polyline points="1 20 1 14 7 14" />
              <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15" />
            </svg>
            Làm mới dữ liệu
          </BaseButton>
        </div>
      </header>

      <!-- BỘ LỌC THỜI GIAN & TÒA NHÀ (SMART FILTER PANEL) -->
      <section data-reveal class="mb-6 rounded-2xl border border-app-border bg-app-surface p-4 sm:p-5 shadow-sm">
        <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
          <!-- Quick Presets -->
          <div class="flex flex-wrap items-center gap-1.5">
            <span class="text-xs font-bold uppercase text-app-muted mr-1">Khoảng thời gian:</span>
            <BaseButton
              :variant="activePreset === '30days' ? 'primary' : 'ghost'"
              size="sm"
              @click="applyDatePreset('30days')"
            >
              30 ngày qua
            </BaseButton>
            <BaseButton
              :variant="activePreset === '3months' ? 'primary' : 'ghost'"
              size="sm"
              @click="applyDatePreset('3months')"
            >
              3 tháng gần đây
            </BaseButton>
            <BaseButton
              :variant="activePreset === '6months' ? 'primary' : 'ghost'"
              size="sm"
              @click="applyDatePreset('6months')"
            >
              6 tháng gần đây
            </BaseButton>
            <BaseButton
              :variant="activePreset === 'thisYear' ? 'primary' : 'ghost'"
              size="sm"
              @click="applyDatePreset('thisYear')"
            >
              Năm nay ({{ now.getFullYear() }})
            </BaseButton>
          </div>

          <!-- Custom Date inputs & Building selector -->
          <div class="flex flex-wrap items-center gap-2.5">
            <div class="w-36">
              <BaseInput
                id="filter-from-date"
                v-model="filters.from"
                type="date"
                placeholder="Từ ngày"
                @change="activePreset = 'custom'"
              />
            </div>
            <span class="text-xs text-app-muted font-bold">→</span>
            <div class="w-36">
              <BaseInput
                id="filter-to-date"
                v-model="filters.to"
                type="date"
                placeholder="Đến ngày"
                @change="activePreset = 'custom'"
              />
            </div>

            <div class="w-44">
              <BaseSelect
                id="filter-building-id"
                v-model="filters.buildingId"
                :options="buildingOptions"
              />
            </div>

            <BaseButton variant="primary" size="md" :loading="loading" @click="loadDashboard">
              Lọc kết quả
            </BaseButton>
          </div>
        </div>
      </section>

      <!-- LOADING STATE KHI CHƯA CÓ DASHBOARD -->
      <section v-if="loading && !dashboard" class="rounded-2xl border border-app-border bg-app-surface p-16 text-center text-app-muted">
        <div class="inline-block h-9 w-9 animate-spin rounded-full border-4 border-teal-500 border-t-transparent" />
        <p class="mt-3 font-semibold text-app-ink">Đang tổng hợp dữ liệu báo cáo đa chiều...</p>
      </section>

      <template v-if="dashboard">
        <!-- 4 KHỐI KPI CHỦ ĐẠO (EXECUTIVE METRIC CARDS) -->
        <section data-reveal class="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <!-- Card 1: Sức chứa & Sinh viên nội trú -->
          <BaseCard class="!p-5 border-l-4 border-l-teal-500">
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold uppercase tracking-wider text-app-muted">Sinh viên đang ở</span>
              <BaseBadge :tone="dashboard.staff.occupancyRate > 90 ? 'warning' : 'success'">
                {{ percent(dashboard.staff.occupancyRate) }}
              </BaseBadge>
            </div>
            <div class="mt-2 flex items-baseline gap-2">
              <span class="text-3xl font-black text-app-ink">{{ dashboard.staff.activeResidents }}</span>
              <span class="text-xs font-semibold text-app-muted">/ {{ dashboard.staff.totalBeds }} giường</span>
            </div>
            <!-- Progress bar occupancy -->
            <div class="mt-3 h-2 w-full overflow-hidden rounded-full bg-app-bg">
              <div
                class="h-full rounded-full bg-teal-500 transition-all duration-700"
                :style="{ width: `${Math.min(100, dashboard.staff.occupancyRate)}%` }"
              />
            </div>
            <p class="mt-2.5 text-xs text-app-muted">
              Còn <strong>{{ dashboard.staff.availableBeds }}</strong> giường trống tại <strong>{{ dashboard.staff.availableRooms }}</strong> phòng.
            </p>
          </BaseCard>

          <!-- Card 2: Tài chính & Công nợ -->
          <BaseCard class="!p-5 border-l-4 border-l-amber-500">
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold uppercase tracking-wider text-app-muted">Công nợ còn tồn</span>
              <BaseBadge tone="warning">
                {{ dashboard.staff.unpaidInvoices }} HĐ chưa thanh toán
              </BaseBadge>
            </div>
            <div class="mt-2 text-2xl font-black text-amber-500">
              {{ compactMoney(dashboard.staff.outstandingDebt) }}
            </div>
            <div class="mt-3 flex items-center justify-between text-xs text-app-muted border-t border-app-border pt-2.5">
              <span>Hóa đơn quá hạn:</span>
              <strong class="font-bold text-rose-500">{{ dashboard.staff.overdueInvoices }} hóa đơn</strong>
            </div>
            <p class="mt-1 text-[11px] text-app-muted">
              Tỷ lệ thu hồi đạt <strong>{{ financeSummary.collectionRate }}%</strong> trong kỳ.
            </p>
          </BaseCard>

          <!-- Card 3: Yêu cầu & Sự cố -->
          <BaseCard class="!p-5 border-l-4 border-l-blue-500">
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold uppercase tracking-wider text-app-muted">Sự cố đang mở</span>
              <span class="flex h-6 w-6 items-center justify-center rounded-full bg-blue-500/15 text-blue-600 dark:text-blue-400 text-xs font-bold">
                🛠️
              </span>
            </div>
            <div class="mt-2 text-3xl font-black text-app-ink">
              {{ dashboard.staff.openIncidents }}
            </div>
            <div class="mt-3 flex items-center justify-between text-xs text-app-muted border-t border-app-border pt-2.5">
              <span>Biên bản vi phạm:</span>
              <strong class="font-bold text-app-ink">{{ dashboard.staff.violationCount }} vụ</strong>
            </div>
            <p class="mt-1 text-[11px] text-app-muted">
              Cần ưu tiên xử lý dứt điểm các sự cố kỹ thuật phòng.
            </p>
          </BaseCard>

          <!-- Card 4: Tuyển sinh & Phân phòng -->
          <BaseCard class="!p-5 border-l-4 border-l-purple-500">
            <div class="flex items-center justify-between">
              <span class="text-xs font-bold uppercase tracking-wider text-app-muted">Đăng ký chờ duyệt</span>
              <span class="flex h-6 w-6 items-center justify-center rounded-full bg-purple-500/15 text-purple-600 dark:text-purple-400 text-xs font-bold">
                📋
              </span>
            </div>
            <div class="mt-2 text-3xl font-black text-purple-600 dark:text-purple-400">
              {{ dashboard.staff.pendingRegistrations }}
            </div>
            <div class="mt-3 flex items-center justify-between text-xs text-app-muted border-t border-app-border pt-2.5">
              <span>Phòng còn chỗ:</span>
              <strong class="font-bold text-emerald-600 dark:text-emerald-400">{{ dashboard.staff.availableRooms }} phòng</strong>
            </div>
            <p class="mt-1 text-[11px] text-app-muted">
              Sẵn sàng phân bổ giường cho sinh viên mới.
            </p>
          </BaseCard>
        </section>

        <!-- THANH ĐIỀU HƯỚNG TAB CHUYÊN ĐỀ -->
        <div data-reveal class="mb-6 flex flex-wrap gap-2 border-b border-app-border pb-3">
          <BaseButton
            :variant="activeTab === 'overview' ? 'primary' : 'ghost'"
            size="md"
            @click="activeTab = 'overview'"
          >
            📊 Tổng quan toàn diện
          </BaseButton>
          <BaseButton
            :variant="activeTab === 'buildings' ? 'primary' : 'ghost'"
            size="md"
            @click="activeTab = 'buildings'"
          >
            🏢 Sơ đồ sức chứa tòa nhà
          </BaseButton>
          <BaseButton
            :variant="activeTab === 'finance' ? 'primary' : 'ghost'"
            size="md"
            @click="activeTab = 'finance'"
          >
            💰 Tài chính &amp; Thu nợ
          </BaseButton>
          <BaseButton
            v-if="isAdmin && dashboard.admin"
            :variant="activeTab === 'admin' ? 'primary' : 'ghost'"
            size="md"
            @click="activeTab = 'admin'"
          >
            🛡️ Quản trị &amp; Audit
          </BaseButton>
          <BaseButton
            :variant="activeTab === 'reports' ? 'primary' : 'ghost'"
            size="md"
            @click="activeTab = 'reports'"
          >
            📑 Báo cáo chi tiết &amp; Xuất dữ liệu
          </BaseButton>
        </div>

        <!-- TAB 1: TỔNG QUAN TOÀN DIỆN -->
        <div v-show="activeTab === 'overview'" class="space-y-6">
          <div data-reveal class="grid gap-6 xl:grid-cols-2">
            <!-- Biểu đồ lấp đầy theo tòa -->
            <BaseCard class="!p-5 sm:!p-6">
              <div class="mb-5 flex items-start justify-between">
                <div>
                  <h2 class="font-display text-lg font-black text-app-ink">Tình trạng lấp đầy theo tòa nhà</h2>
                  <p class="mt-1 text-xs text-app-muted">Tỷ lệ sinh viên đang ở trên tổng số giường của từng tòa.</p>
                </div>
                <BaseBadge tone="neutral">Mức trần 100%</BaseBadge>
              </div>
              <BaseBarChart :items="occupancyChart" value-label="Tỷ lệ lấp đầy" :formatter="percent" />
            </BaseCard>

            <!-- Biểu đồ tài chính theo tháng -->
            <BaseCard class="!p-5 sm:!p-6">
              <div class="mb-5 flex items-start justify-between">
                <div>
                  <h2 class="font-display text-lg font-black text-app-ink">Tài chính &amp; Doanh thu theo tháng</h2>
                  <p class="mt-1 text-xs text-app-muted">So sánh tổng tiền phát hành và thực tế đã thu được.</p>
                </div>
                <div class="text-right">
                  <span class="text-xs text-app-muted">Thu hồi: </span>
                  <strong class="text-xs font-bold text-emerald-600 dark:text-emerald-400">
                    {{ financeSummary.collectionRate }}%
                  </strong>
                </div>
              </div>
              <BaseBarChart :items="financeChart" value-label="Đã phát hành" secondary-label="Đã thu" :formatter="compactMoney" />
            </BaseCard>
          </div>

          <div data-reveal class="grid gap-6 xl:grid-cols-2">
            <!-- Vi phạm nội quy -->
            <BaseCard class="!p-5 sm:!p-6">
              <div class="mb-5">
                <h2 class="font-display text-lg font-black text-app-ink">Phân loại vi phạm nội quy</h2>
                <p class="mt-1 text-xs text-app-muted">Cơ cấu biên bản vi phạm phát sinh trong khoảng thời gian đã chọn.</p>
              </div>
              <BaseDonutChart
                :items="violationDonutData"
                :size="150"
                center-label="Tổng biên bản"
                :center-value="String(dashboard.staff.violationCount)"
              />
            </BaseCard>

            <!-- Thông số vận hành & hỗ trợ nhanh -->
            <BaseCard class="!p-5 sm:!p-6 flex flex-col justify-between">
              <div>
                <h2 class="font-display text-lg font-black text-app-ink">Tóm lược vận hành nội trú</h2>
                <p class="mt-1 text-xs text-app-muted">Trạng thái hiện tại của cơ sở vật chất và an ninh KTX.</p>
                <div class="mt-5 grid grid-cols-2 gap-3 text-sm">
                  <div class="rounded-xl bg-app-bg p-3.5">
                    <span class="text-xs text-app-muted">Tổng số phòng</span>
                    <strong class="mt-1 block text-xl text-app-ink">{{ dashboard.staff.totalRooms }} phòng</strong>
                  </div>
                  <div class="rounded-xl bg-app-bg p-3.5">
                    <span class="text-xs text-app-muted">Phòng còn chỗ</span>
                    <strong class="mt-1 block text-xl text-emerald-600 dark:text-emerald-400">{{ dashboard.staff.availableRooms }} phòng</strong>
                  </div>
                  <div class="rounded-xl bg-app-bg p-3.5">
                    <span class="text-xs text-app-muted">Tổng số giường</span>
                    <strong class="mt-1 block text-xl text-app-ink">{{ dashboard.staff.totalBeds }} giường</strong>
                  </div>
                  <div class="rounded-xl bg-app-bg p-3.5">
                    <span class="text-xs text-app-muted">Giường còn trống</span>
                    <strong class="mt-1 block text-xl text-teal-600 dark:text-teal-400">{{ dashboard.staff.availableBeds }} giường</strong>
                  </div>
                </div>
              </div>
              <div class="mt-5 rounded-xl border border-app-border bg-app-surface p-3 text-xs text-app-muted flex items-center justify-between">
                <span>Dữ liệu báo cáo từ: <strong>{{ formatDateVi(dashboard.from) }}</strong> đến <strong>{{ formatDateVi(dashboard.to) }}</strong></span>
                <span class="font-mono text-[11px]">{{ formatDateTimeVi(dashboard.generatedAt) }}</span>
              </div>
            </BaseCard>
          </div>
        </div>

        <!-- TAB 2: SƠ ĐỒ SỨC CHỨA TÒA NHÀ -->
        <div v-show="activeTab === 'buildings'" class="space-y-6">
          <div data-reveal class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            <article
              v-for="b in dashboard.buildings"
              :key="b.buildingId"
              class="rounded-2xl border border-app-border bg-app-surface p-5 shadow-sm transition-all hover:shadow-md"
            >
              <div class="flex items-start justify-between">
                <div>
                  <span class="font-mono text-xs font-bold uppercase text-app-muted">Mã tòa</span>
                  <h3 class="font-display text-xl font-black text-app-ink">Tòa {{ b.buildingCode }}</h3>
                  <p class="text-xs text-app-muted truncate" :title="b.buildingName">{{ b.buildingName }}</p>
                </div>
                <BaseBadge :tone="b.occupancyRate > 90 ? 'warning' : 'success'">
                  {{ percent(b.occupancyRate) }}
                </BaseBadge>
              </div>

              <!-- Thanh đo lường -->
              <div class="mt-4">
                <div class="flex justify-between text-xs font-semibold text-app-muted mb-1.5">
                  <span>Đã ở: {{ b.occupiedBeds }}</span>
                  <span>Trống: {{ b.availableBeds }}</span>
                </div>
                <div class="h-2.5 w-full overflow-hidden rounded-full bg-app-bg">
                  <div
                    class="h-full rounded-full transition-all duration-700"
                    :class="b.occupancyRate > 90 ? 'bg-amber-500' : 'bg-teal-500'"
                    :style="{ width: `${Math.min(100, b.occupancyRate)}%` }"
                  />
                </div>
              </div>

              <div class="mt-4 border-t border-app-border pt-3 text-xs flex justify-between text-app-muted">
                <span>Tổng sức chứa:</span>
                <strong class="font-bold text-app-ink">{{ b.totalBeds }} giường</strong>
              </div>
            </article>
          </div>
        </div>

        <!-- TAB 3: TÀI CHÍNH & THU TIỀN -->
        <div v-show="activeTab === 'finance'" class="space-y-6">
          <div data-reveal class="grid gap-4 sm:grid-cols-3">
            <BaseCard class="!p-5">
              <span class="text-xs font-bold uppercase text-app-muted">Tổng tiền phát hành</span>
              <p class="mt-2 text-2xl font-black text-app-ink">{{ money(financeSummary.totalBilled) }}</p>
              <p class="mt-2 text-xs text-app-muted">Trong giai đoạn {{ formatDateVi(dashboard.from) }} – {{ formatDateVi(dashboard.to) }}</p>
            </BaseCard>
            <BaseCard class="!p-5">
              <span class="text-xs font-bold uppercase text-app-muted">Tổng tiền thực thu</span>
              <p class="mt-2 text-2xl font-black text-emerald-600 dark:text-emerald-400">{{ money(financeSummary.totalCollected) }}</p>
              <p class="mt-2 text-xs text-app-muted">Tỷ lệ thu hồi {{ financeSummary.collectionRate }}%</p>
            </BaseCard>
            <BaseCard class="!p-5">
              <span class="text-xs font-bold uppercase text-app-muted">Nợ tồn đọng</span>
              <p class="mt-2 text-2xl font-black text-amber-500">{{ money(financeSummary.totalOutstanding) }}</p>
              <p class="mt-2 text-xs text-app-muted">Cần đôn đốc thanh toán</p>
            </BaseCard>
          </div>

          <BaseCard data-reveal class="!p-6">
            <div class="mb-5">
              <h3 class="font-display text-lg font-black text-app-ink">Chi tiết tài chính theo từng tháng</h3>
              <p class="mt-1 text-xs text-app-muted">Đối soát hóa đơn phát hành, số tiền thu về và nợ còn lại.</p>
            </div>
            <div class="overflow-x-auto">
              <div class="min-w-[650px] divide-y divide-app-border text-sm">
                <div class="grid grid-cols-[140px_1fr_1fr_1fr_100px] py-3 text-xs font-bold uppercase text-app-muted bg-app-bg px-4 rounded-xl">
                  <div>Tháng</div>
                  <div class="text-right">Đã phát hành</div>
                  <div class="text-right">Đã thu</div>
                  <div class="text-right">Còn nợ</div>
                  <div class="text-right">Tỷ lệ thu</div>
                </div>
                <div
                  v-for="item in dashboard.monthlyFinance"
                  :key="item.month"
                  class="grid grid-cols-[140px_1fr_1fr_1fr_100px] py-3.5 px-4 items-center hover:bg-app-bg/40 transition-colors"
                >
                  <div class="font-semibold text-app-ink">{{ formatMonthVi(item.month) }}</div>
                  <div class="text-right font-mono text-app-ink">{{ money(item.billed) }}</div>
                  <div class="text-right font-mono font-bold text-emerald-600 dark:text-emerald-400">{{ money(item.collected) }}</div>
                  <div class="text-right font-mono text-amber-500">{{ money(item.outstanding) }}</div>
                  <div class="text-right font-bold text-xs" :class="item.billed > 0 && item.collected / item.billed >= 0.8 ? 'text-emerald-500' : 'text-amber-500'">
                    {{ item.billed > 0 ? Math.round((item.collected / item.billed) * 100) : 0 }}%
                  </div>
                </div>
              </div>
            </div>
          </BaseCard>
        </div>

        <!-- TAB 4: QUẢN TRỊ & AUDIT (CHỈ DÀNH CHO ADMIN) -->
        <div v-if="isAdmin && dashboard.admin" v-show="activeTab === 'admin'" class="space-y-6">
          <div data-reveal class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <BaseCard class="!p-5">
              <p class="text-xs font-bold uppercase text-app-muted">Tổng tài khoản</p>
              <strong class="mt-2 block text-3xl font-black text-app-ink">{{ dashboard.admin.totalAccounts }}</strong>
            </BaseCard>
            <BaseCard class="!p-5">
              <p class="text-xs font-bold uppercase text-app-muted">Đang hoạt động</p>
              <strong class="mt-2 block text-3xl font-black text-emerald-500">{{ dashboard.admin.activeAccounts }}</strong>
            </BaseCard>
            <BaseCard class="!p-5">
              <p class="text-xs font-bold uppercase text-app-muted">Bị khóa</p>
              <strong class="mt-2 block text-3xl font-black text-rose-500">{{ dashboard.admin.lockedAccounts }}</strong>
            </BaseCard>
            <BaseCard class="!p-5">
              <p class="text-xs font-bold uppercase text-app-muted">Sự kiện Audit</p>
              <strong class="mt-2 block text-3xl font-black text-teal-600 dark:text-teal-400">{{ dashboard.admin.auditEvents }}</strong>
            </BaseCard>
          </div>

          <div data-reveal class="grid gap-6 xl:grid-cols-2">
            <!-- Cơ cấu vai trò người dùng -->
            <BaseCard class="!p-6">
              <div class="mb-5">
                <h3 class="font-display text-lg font-black text-app-ink">Phân bố vai trò tài khoản</h3>
                <p class="mt-1 text-xs text-app-muted">Tỷ lệ Quản trị viên, Nhân viên và Sinh viên.</p>
              </div>
              <BaseDonutChart
                :items="accountRoleDonutData"
                :size="150"
                center-label="Tài khoản"
                :center-value="String(dashboard.admin.totalAccounts)"
              />
            </BaseCard>

            <!-- 8 Nhóm thao tác audit nổi bật -->
            <BaseCard class="!p-6">
              <div class="mb-5">
                <h3 class="font-display text-lg font-black text-app-ink">Hoạt động Audit nổi bật</h3>
                <p class="mt-1 text-xs text-app-muted">Tám nhóm thao tác người dùng phát sinh nhiều nhất.</p>
              </div>
              <BaseBarChart :items="auditChart" value-label="Số thao tác" />
            </BaseCard>
          </div>
        </div>

        <!-- TAB 5: BÁO CÁO CHI TIẾT & TRÍCH XUẤT DỮ LIỆU -->
        <div v-show="activeTab === 'reports'" class="space-y-6">
          <section data-reveal class="rounded-2xl border border-app-border bg-app-surface p-5 shadow-sm">
            <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
              <div>
                <h2 class="font-display text-xl font-black text-app-ink">Trích xuất báo cáo dữ liệu</h2>
                <p class="mt-1 text-xs text-app-muted">Xem chi tiết theo từng bảng dữ liệu, tìm kiếm nhanh và tải file Excel/CSV.</p>
              </div>

              <!-- Thanh công cụ: Chọn loại báo cáo + Tìm kiếm + Export -->
              <div class="flex flex-wrap items-end gap-3">
                <div class="w-64">
                  <BaseLabel for-id="report-type-select">Loại báo cáo</BaseLabel>
                  <BaseSelect
                    id="report-type-select"
                    :model-value="reportType"
                    :options="reportTypes"
                    @update:model-value="changeReportType"
                  />
                </div>

                <div class="w-56">
                  <BaseLabel for-id="report-search-input">Tìm kiếm trong bảng</BaseLabel>
                  <BaseInput
                    id="report-search-input"
                    v-model="reportSearch"
                    placeholder="Gõ từ khóa tìm kiếm..."
                  />
                </div>

                <BaseButton variant="secondary" size="md" :loading="exporting" @click="exportCsv">
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
                    <polyline points="7 10 12 15 17 10" />
                    <line x1="12" y1="15" x2="12" y2="3" />
                  </svg>
                  Xuất CSV
                </BaseButton>

                <BaseButton variant="primary" size="md" :loading="exporting" @click="exportExcel">
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                    <polyline points="14 2 14 8 20 8" />
                    <line x1="16" y1="13" x2="8" y2="13" />
                    <line x1="16" y1="17" x2="8" y2="17" />
                    <polyline points="10 9 9 9 8 9" />
                  </svg>
                  Xuất Excel
                </BaseButton>
              </div>
            </div>

            <!-- Bảng dữ liệu BaseDataTable -->
            <div class="mt-5 overflow-hidden rounded-xl border border-app-border bg-app-surface">
              <BaseDataTable
                :columns="report?.columns || []"
                :rows="paginatedReportRows"
                :formatter="displayCell"
                empty-text="Không tìm thấy bản ghi nào phù hợp trong khoảng thời gian đã chọn."
              />

              <!-- Chân trang phân trang -->
              <div v-if="filteredReportRows.length" class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 border-t border-app-border px-5 py-3.5 text-xs text-app-muted bg-app-bg">
                <div>
                  Hiển thị <strong>{{ paginatedReportRows.length }}</strong> / <strong>{{ filteredReportRows.length }}</strong> dòng
                  <span v-if="reportSearch">(đã lọc theo "{{ reportSearch }}")</span>
                </div>

                <div class="flex items-center gap-2">
                  <span class="mr-2">Trang {{ reportPage }} / {{ totalReportPages }}</span>
                  <BaseButton
                    variant="ghost"
                    size="sm"
                    :disabled="reportPage <= 1"
                    @click="reportPage--"
                  >
                    Trước
                  </BaseButton>
                  <BaseButton
                    variant="ghost"
                    size="sm"
                    :disabled="reportPage >= totalReportPages"
                    @click="reportPage++"
                  >
                    Sau
                  </BaseButton>
                </div>
              </div>
            </div>
          </section>
        </div>
      </template>
    </main>
  </AppLayout>
</template>
