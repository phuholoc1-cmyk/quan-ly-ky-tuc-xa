<script setup lang="ts">
import { showFormFeedback } from '@/composables/useApiFeedback'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import BaseCard from '@/components/base/BaseCard.vue'
import BaseCheckbox from '@/components/base/BaseCheckbox.vue'
import BaseField from '@/components/base/BaseField.vue'
import BaseInput from '@/components/base/BaseInput.vue'
import BaseLabel from '@/components/base/BaseLabel.vue'
import BaseModal from '@/components/base/BaseModal.vue'
import BaseSelect from '@/components/base/BaseSelect.vue'
import { useToast } from '@/composables/useToast'
import { apiErrorMessage } from '@/utils/apiError'
import { enumLabel, formatDateVi, formatMonthVi } from '@/utils/display'
import {
  billingService,
  type Meter,
  type MeterReading,
  type Tariff,
  type UtilityType,
} from '@/services/billingService'
import { facilityService, type Room } from '@/services/facilityService'

const toast = useToast()
const loading = ref(true)
const saving = ref(false)

// Cấu hình kỳ ghi chỉ số (Mặc định: tháng hiện tại)
const now = new Date()
const currentMonthIso = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
const selectedMonth = ref(currentMonthIso)

// Utility Type: Mặc định là Điện (ELECTRICITY)
const activeUtility = ref<UtilityType>('ELECTRICITY')

// Dữ liệu gốc từ API
const rooms = ref<Room[]>([])
const meters = ref<Meter[]>([])
const readings = ref<MeterReading[]>([])
const tariffs = ref<Tariff[]>([])

// Trạng thái giao diện
const viewMode = ref<'list' | 'grid' | 'batch'>('list')
const searchKeyword = ref('')
const selectedBuilding = ref('')
const statusFilter = ref<'ALL' | 'PENDING' | 'RECORDED' | 'ABNORMAL' | 'NO_METER'>('ALL')

// Dialog states
const dialogMode = ref<'' | 'reading' | 'meter' | 'tariff' | 'history'>('')
const editingReadingId = ref('')
const editingMeterId = ref('')
const selectedRoomForHistory = ref<RoomWithMeter | null>(null)

// Forms
const readingForm = reactive({
  roomId: '',
  meterId: '',
  meterCode: '',
  roomLabel: '',
  billingPeriod: `${currentMonthIso}-01`,
  previousValue: 0,
  currentValue: '',
  resetRecorded: false,
  note: '',
})

const meterForm = reactive({
  roomId: '',
  meterCode: '',
  utilityType: 'ELECTRICITY' as UtilityType,
  unit: 'kWh',
  status: 'ACTIVE' as Meter['status'],
})

const tariffForm = reactive({
  id: '',
  utilityType: 'ELECTRICITY' as UtilityType,
  unitPrice: '2500',
  effectiveFrom: `${currentMonthIso}-01`,
  effectiveTo: '',
  active: true,
})

// Chế độ ghi nhanh (Batch Entry)
const batchInputs = reactive<Record<string, { currentValue: string; reset: boolean; note: string; saving: boolean }>>({})

// Định dạng tiền tệ và số
function money(val?: number | string | null) {
  return new Intl.NumberFormat('vi-VN').format(Number(val || 0)) + ' đ'
}
function formatNumber(val?: number | string | null) {
  return new Intl.NumberFormat('vi-VN').format(Number(val || 0))
}

// Lấy danh sách tòa nhà duy nhất
const buildingOptions = computed(() => {
  const codes = new Set<string>()
  rooms.value.forEach((r) => {
    if (r.buildingCode) codes.add(r.buildingCode)
  })
  const list = Array.from(codes).sort()
  return [
    { value: '', label: 'Tất cả các tòa' },
    ...list.map((code) => ({ value: code, label: `Tòa ${code}` })),
  ]
})

// Đơn giá điện hiện hành đang áp dụng
const activeTariff = computed(() => {
  return (
    tariffs.value.find(
      (t) => t.utilityType === activeUtility.value && t.active,
    ) || tariffs.value.find((t) => t.utilityType === activeUtility.value)
  )
})
const currentUnitPrice = computed(() => Number(activeTariff.value?.unitPrice || 2500))

// Kiểu dữ liệu phòng kết hợp công tơ & chỉ số kỳ này
export interface RoomWithMeter {
  room: Room
  meter?: Meter
  reading?: MeterReading
  previousReading?: MeterReading
  baselineValue: number
  status: 'NO_METER' | 'PENDING' | 'RECORDED'
  consumption: number
  cost: number
  isAbnormal: boolean
}

// Danh sách phòng kết hợp đầy đủ thông tin kỳ chọn
const roomsWithUtility = computed<RoomWithMeter[]>(() => {
  const selectedPeriodPrefix = selectedMonth.value // YYYY-MM

  return rooms.value.map((room) => {
    // Tìm công tơ của phòng theo utility hiện tại
    const meter = meters.value.find(
      (m) => m.roomId === room.id && m.utilityType === activeUtility.value,
    )

    if (!meter) {
      return {
        room,
        meter: undefined,
        reading: undefined,
        previousReading: undefined,
        baselineValue: 0,
        status: 'NO_METER',
        consumption: 0,
        cost: 0,
        isAbnormal: false,
      }
    }

    // Tìm reading của kỳ hiện tại
    const currentReading = readings.value.find(
      (r) =>
        r.meterId === meter.id &&
        r.billingPeriod.startsWith(selectedPeriodPrefix),
    )

    // Tìm reading của kỳ trước liền kề để làm tham chiếu
    const pastReadings = readings.value
      .filter(
        (r) =>
          r.meterId === meter.id &&
          r.billingPeriod.slice(0, 7) < selectedPeriodPrefix,
      )
      .sort((a, b) => b.billingPeriod.localeCompare(a.billingPeriod))
    const previousReading = pastReadings[0]

    const baselineValue = currentReading
      ? currentReading.previousValue
      : previousReading
      ? previousReading.currentValue
      : 0

    const consumption = currentReading ? currentReading.consumption : 0
    const cost = consumption * currentUnitPrice.value
    const isAbnormal = consumption > 250 // Tiêu thụ trên 250 kWh/tháng hoặc bất thường

    return {
      room,
      meter,
      reading: currentReading,
      previousReading,
      baselineValue,
      status: currentReading ? 'RECORDED' : 'PENDING',
      consumption,
      cost,
      isAbnormal,
    }
  })
})

// Danh sách sau khi áp dụng bộ lọc
const filteredRooms = computed(() => {
  const kw = searchKeyword.value.trim().toLowerCase()
  const bldg = selectedBuilding.value

  return roomsWithUtility.value.filter((item) => {
    if (bldg && item.room.buildingCode !== bldg) return false

    if (kw) {
      const matchRoom = item.room.roomNumber.toLowerCase().includes(kw)
      const matchBuilding = item.room.buildingCode?.toLowerCase().includes(kw)
      const matchMeter = item.meter?.meterCode.toLowerCase().includes(kw)
      if (!matchRoom && !matchBuilding && !matchMeter) return false
    }

    if (statusFilter.value === 'PENDING') return item.status === 'PENDING'
    if (statusFilter.value === 'RECORDED') return item.status === 'RECORDED'
    if (statusFilter.value === 'ABNORMAL') return item.isAbnormal
    if (statusFilter.value === 'NO_METER') return item.status === 'NO_METER'

    return true
  })
})

// KPI Thống kê kỳ này
const stats = computed(() => {
  const all = roomsWithUtility.value
  const withMeter = all.filter((i) => i.meter)
  const recorded = all.filter((i) => i.status === 'RECORDED')
  const pending = all.filter((i) => i.status === 'PENDING')
  const abnormal = all.filter((i) => i.isAbnormal)
  const noMeter = all.filter((i) => i.status === 'NO_METER')

  const totalKwh = recorded.reduce((sum, i) => sum + i.consumption, 0)
  const totalCost = totalKwh * currentUnitPrice.value
  const progressPercent = withMeter.length
    ? Math.round((recorded.length / withMeter.length) * 100)
    : 0

  return {
    totalRooms: all.length,
    withMeterCount: withMeter.length,
    recordedCount: recorded.length,
    pendingCount: pending.length,
    abnormalCount: abnormal.length,
    noMeterCount: noMeter.length,
    progressPercent,
    totalKwh,
    totalCost,
  }
})

// Tính toán realtime khi nhập chỉ số trong modal
const calculatedConsumption = computed(() => {
  if (readingForm.currentValue === '') return null
  const current = Number(readingForm.currentValue)
  if (Number.isNaN(current)) return null
  if (readingForm.resetRecorded) {
    return current
  }
  return current - readingForm.previousValue
})

const calculatedCost = computed(() => {
  if (calculatedConsumption.value === null) return null
  return Math.max(0, calculatedConsumption.value) * currentUnitPrice.value
})

const isReadingInvalid = computed(() => {
  if (readingForm.currentValue === '') return false
  const current = Number(readingForm.currentValue)
  if (Number.isNaN(current) || current < 0) return true
  if (!readingForm.resetRecorded && current < readingForm.previousValue) return true
  return false
})

// Khởi tạo và tải dữ liệu
async function loadData() {
  loading.value = true
  try {
    const [roomRes, meterData, readingData, tariffData] = await Promise.all([
      facilityService.getRooms({ size: 1000 }),
      billingService.meters(),
      billingService.readings(),
      billingService.tariffs(),
    ])
    rooms.value = roomRes?.data?.content ?? []
    meters.value = meterData
    readings.value = readingData
    tariffs.value = tariffData

    // Đồng bộ input cho batch
    syncBatchInputs()
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không tải được dữ liệu điện nước.'))
  } finally {
    loading.value = false
  }
}

function syncBatchInputs() {
  filteredRooms.value.forEach((item) => {
    if (item.meter && item.status === 'PENDING') {
      if (!batchInputs[item.meter.id]) {
        batchInputs[item.meter.id] = {
          currentValue: '',
          reset: false,
          note: '',
          saving: false,
        }
      }
    }
  })
}

watch([selectedMonth, filteredRooms], () => {
  syncBatchInputs()
})

// Mở modal Ghi số cho một phòng cụ thể
function openRecordModal(item: RoomWithMeter) {
  if (!item.meter) {
    // Nếu chưa có công tơ -> mở modal thêm công tơ trước
    openCreateMeterModal(item.room)
    return
  }

  editingReadingId.value = item.reading?.id || ''
  readingForm.roomId = item.room.id
  readingForm.meterId = item.meter.id
  readingForm.meterCode = item.meter.meterCode
  readingForm.roomLabel = `${item.room.buildingCode} - P.${item.room.roomNumber}`
  readingForm.billingPeriod = `${selectedMonth.value}-01`
  readingForm.previousValue = item.baselineValue
  readingForm.currentValue = item.reading ? String(item.reading.currentValue) : ''
  readingForm.resetRecorded = item.reading ? item.reading.resetRecorded : false
  readingForm.note = item.reading?.note || ''

  dialogMode.value = 'reading'
}

// Mở modal Thêm công tơ cho phòng
function openCreateMeterModal(preselectedRoom?: Room) {
  editingMeterId.value = ''
  meterForm.roomId = preselectedRoom?.id || rooms.value[0]?.id || ''
  meterForm.meterCode = preselectedRoom ? `CT-${preselectedRoom.buildingCode}${preselectedRoom.roomNumber}-E` : ''
  meterForm.utilityType = activeUtility.value
  meterForm.unit = activeUtility.value === 'ELECTRICITY' ? 'kWh' : 'm3'
  meterForm.status = 'ACTIVE'
  dialogMode.value = 'meter'
}

// Mở modal Biểu giá
function openTariffModal() {
  const current = activeTariff.value
  if (current) {
    tariffForm.id = current.id
    tariffForm.utilityType = current.utilityType
    tariffForm.unitPrice = String(current.unitPrice)
    tariffForm.effectiveFrom = current.effectiveFrom
    tariffForm.effectiveTo = current.effectiveTo || ''
    tariffForm.active = current.active
  } else {
    tariffForm.id = ''
    tariffForm.utilityType = activeUtility.value
    tariffForm.unitPrice = '2500'
    tariffForm.effectiveFrom = `${selectedMonth.value}-01`
    tariffForm.effectiveTo = ''
    tariffForm.active = true
  }
  dialogMode.value = 'tariff'
}

// Xem lịch sử chỉ số của 1 phòng
function openHistoryModal(item: RoomWithMeter) {
  selectedRoomForHistory.value = item
  dialogMode.value = 'history'
}

// Lưu chỉ số điện từ Modal
async function submitReading() {
  if (isReadingInvalid.value) {
    await showFormFeedback('Hãy kiểm tra chỉ số mới trước khi lưu.', { currentValue: 'Nhập chỉ số không âm, không nhỏ hơn chỉ số cũ; chỉ chọn đặt lại khi công tơ thực sự được thay hoặc đặt lại.' })
    toast.error('Chỉ số mới không hợp lệ. Vui lòng kiểm tra lại!')
    return
  }

  saving.value = true
  try {
    const payload = {
      meterId: readingForm.meterId,
      billingPeriod: readingForm.billingPeriod,
      currentValue: Number(readingForm.currentValue),
      resetRecorded: readingForm.resetRecorded,
      note: readingForm.note,
    }

    if (editingReadingId.value) {
      await billingService.updateReading(editingReadingId.value, {
        currentValue: payload.currentValue,
        resetRecorded: payload.resetRecorded,
        note: payload.note,
      })
      toast.success(`Đã cập nhật chỉ số phòng ${readingForm.roomLabel}`)
    } else {
      await billingService.createReading(payload)
      toast.success(`Đã ghi chỉ số thành công cho phòng ${readingForm.roomLabel}`)
    }

    dialogMode.value = ''
    await loadData()
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể lưu chỉ số điện.'))
  } finally {
    saving.value = false
  }
}

// Lưu nhanh một dòng trong Batch Entry
async function submitBatchItem(item: RoomWithMeter) {
  if (!item.meter) return
  const input = batchInputs[item.meter.id]
  if (!input || !input.currentValue) {
    toast.warning(`Vui lòng nhập chỉ số mới cho phòng ${item.room.roomNumber}`)
    return
  }

  const currentVal = Number(input.currentValue)
  if (Number.isNaN(currentVal) || currentVal < 0) {
    toast.error(`Chỉ số phòng ${item.room.roomNumber} không hợp lệ`)
    return
  }

  if (!input.reset && currentVal < item.baselineValue) {
    toast.error(`Chỉ số mới (${currentVal}) nhỏ hơn chỉ số cũ (${item.baselineValue}) của phòng ${item.room.roomNumber}`)
    return
  }

  input.saving = true
  try {
    await billingService.createReading({
      meterId: item.meter.id,
      billingPeriod: `${selectedMonth.value}-01`,
      currentValue: currentVal,
      resetRecorded: input.reset,
      note: input.note,
    })
    toast.success(`Đã lưu P.${item.room.roomNumber}: ${currentVal - item.baselineValue} kWh`)
    await loadData()
  } catch (cause) {
    toast.error(apiErrorMessage(cause, `Lỗi lưu P.${item.room.roomNumber}`))
  } finally {
    if (batchInputs[item.meter.id]) {
      batchInputs[item.meter.id].saving = false
    }
  }
}

// Lưu công tơ mới
async function submitMeter() {
  saving.value = true
  try {
    if (editingMeterId.value) {
      await billingService.updateMeter(editingMeterId.value, {
        meterCode: meterForm.meterCode,
        unit: meterForm.unit,
        status: meterForm.status,
      })
      toast.success('Đã cập nhật thông tin công tơ.')
    } else {
      await billingService.createMeter(meterForm)
      toast.success('Đã gắn công tơ mới cho phòng thành công.')
    }
    dialogMode.value = ''
    await loadData()
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể lưu công tơ.'))
  } finally {
    saving.value = false
  }
}

// Lưu đơn giá điện
async function submitTariff() {
  saving.value = true
  try {
    const payload = {
      utilityType: tariffForm.utilityType,
      unitPrice: Number(tariffForm.unitPrice),
      effectiveFrom: tariffForm.effectiveFrom,
      effectiveTo: tariffForm.effectiveTo || null,
      active: tariffForm.active,
    }
    if (tariffForm.id) {
      await billingService.updateTariff(tariffForm.id, payload)
      toast.success('Đã cập nhật đơn giá điện áp dụng.')
    } else {
      await billingService.createTariff(payload)
      toast.success('Đã thêm đơn giá điện mới.')
    }
    dialogMode.value = ''
    await loadData()
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể lưu đơn giá.'))
  } finally {
    saving.value = false
  }
}

// Xuất file CSV danh sách chỉ số tháng này
function exportCsv() {
  const headers = ['Tòa', 'Phòng', 'Mã công tơ', 'Kỳ ghi', 'Chỉ số cũ', 'Chỉ số mới', 'Tiêu thụ (kWh)', 'Đơn giá', 'Thành tiền (VND)', 'Trạng thái', 'Ghi chú']
  const rows = roomsWithUtility.value.map((item) => {
    return [
      item.room.buildingCode,
      item.room.roomNumber,
      item.meter?.meterCode || 'Chưa gắn',
      selectedMonth.value,
      item.baselineValue,
      item.reading ? item.reading.currentValue : '',
      item.consumption,
      currentUnitPrice.value,
      item.cost,
      item.status === 'RECORDED' ? 'Đã ghi' : item.status === 'PENDING' ? 'Chưa ghi' : 'Chưa có công tơ',
      item.reading?.note || '',
    ]
  })

  const csvContent =
    '\uFEFF' +
    [headers.join(','), ...rows.map((r) => r.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(','))].join('\n')

  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.setAttribute('href', url)
  link.setAttribute('download', `Bang_ghi_chi_so_dien_${selectedMonth.value}.csv`)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  toast.success('Đã tải xuống bảng kê chỉ số điện.')
}

onMounted(loadData)
</script>

<template>
  <AppLayout>
    <main class="mx-auto w-full max-w-[1500px] p-5 sm:p-7 lg:p-10">
      <!-- HEADER ĐỒNG BỘ 100% VỚI TRANG HÓA ĐƠN & DỊCH VỤ -->
      <header class="mb-7 flex flex-col justify-between gap-5 xl:flex-row xl:items-end">
        <div>
          <p class="font-mono text-xs font-bold uppercase tracking-[0.2em] text-app-primary">
            Quản lý tài chính &amp; điện nước nội trú
          </p>
          <h1 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-app-ink sm:text-5xl">
            Quản lý Chỉ số Điện
          </h1>
          <p class="mt-2 max-w-3xl text-app-muted">
            Theo dõi công tơ, ghi chỉ số định kỳ, kiểm soát sản lượng tiêu thụ và liên kết tính hóa đơn từng phòng.
          </p>
        </div>
        <div class="grid grid-cols-2 gap-2 sm:grid-cols-4">
          <BaseButton @click="openCreateMeterModal()">Thêm công tơ</BaseButton>
          <BaseButton @click="openTariffModal">Thêm đơn giá</BaseButton>
          <BaseButton @click="exportCsv">Xuất bảng kê</BaseButton>
          <BaseButton variant="secondary" @click="loadData">Làm mới</BaseButton>
        </div>
      </header>

      <!-- 4 THẺ METRICS ĐỒNG BỘ NGUYÊN BẢN TRANG HÓA ĐƠN -->
      <section class="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <BaseCard class="!p-5">
          <p class="text-xs font-bold uppercase text-app-muted">Tiến độ kỳ {{ formatMonthVi(selectedMonth) }}</p>
          <p class="mt-2 text-3xl font-extrabold text-app-ink">{{ stats.recordedCount }} / {{ stats.withMeterCount }}</p>
        </BaseCard>

        <BaseCard class="!p-5">
          <p class="text-xs font-bold uppercase text-app-muted">Sản lượng tiêu thụ</p>
          <p class="mt-2 text-2xl font-extrabold text-amber-500">{{ formatNumber(stats.totalKwh) }} kWh</p>
        </BaseCard>

        <BaseCard class="!p-5">
          <p class="text-xs font-bold uppercase text-app-muted">Tiền điện phát sinh</p>
          <p class="mt-2 text-2xl font-extrabold text-emerald-500">{{ money(stats.totalCost) }}</p>
        </BaseCard>

        <BaseCard class="!p-5">
          <p class="text-xs font-bold uppercase text-app-muted">Công tơ hoạt động</p>
          <p class="mt-2 text-3xl font-extrabold text-app-ink">{{ stats.withMeterCount }}</p>
        </BaseCard>
      </section>

      <!-- THANH TAB TRẠNG THÁI CHUẨN TRANG HÓA ĐƠN -->
      <div class="mb-5 flex flex-wrap gap-2 rounded-app-lg border border-app-border bg-app-surface p-2">
        <BaseButton :variant="statusFilter === 'ALL' ? 'primary' : 'ghost'" @click="statusFilter = 'ALL'">
          Tất cả ({{ stats.totalRooms }})
        </BaseButton>
        <BaseButton :variant="statusFilter === 'PENDING' ? 'primary' : 'ghost'" @click="statusFilter = 'PENDING'">
          Chưa ghi số ({{ stats.pendingCount }})
        </BaseButton>
        <BaseButton :variant="statusFilter === 'RECORDED' ? 'primary' : 'ghost'" @click="statusFilter = 'RECORDED'">
          Đã ghi số ({{ stats.recordedCount }})
        </BaseButton>
        <BaseButton v-if="stats.abnormalCount" :variant="statusFilter === 'ABNORMAL' ? 'primary' : 'ghost'" @click="statusFilter = 'ABNORMAL'">
          Tiêu thụ cao ({{ stats.abnormalCount }})
        </BaseButton>
        <BaseButton v-if="stats.noMeterCount" :variant="statusFilter === 'NO_METER' ? 'primary' : 'ghost'" @click="statusFilter = 'NO_METER'">
          Chưa có công tơ ({{ stats.noMeterCount }})
        </BaseButton>
      </div>

      <!-- THANH ĐIỀU KHIỂN BỘ LỌC & GÓC NHÌN (KỲ GHI, TÒA NHÀ, TÌM KIẾM, VIEW) -->
      <div class="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div class="flex flex-wrap items-center gap-2.5">
          <div class="flex items-center gap-2 rounded-xl border border-app-border bg-app-surface px-3 py-1.5 shadow-xs">
            <span class="text-xs font-bold uppercase text-app-muted">Kỳ ghi:</span>
            <div class="w-36">
              <BaseInput id="select-month-input" v-model="selectedMonth" type="month" />
            </div>
          </div>
          <div class="w-40">
            <BaseSelect id="filter-building" v-model="selectedBuilding" :options="buildingOptions" />
          </div>
          <div class="w-56">
            <BaseInput id="search-room" v-model="searchKeyword" placeholder="Tìm phòng / mã công tơ..." />
          </div>
        </div>

        <div class="flex items-center gap-1.5 rounded-app-md border border-app-border bg-app-surface p-1">
          <BaseButton :variant="viewMode === 'list' ? 'primary' : 'ghost'" size="sm" @click="viewMode = 'list'">
            Danh sách
          </BaseButton>
          <BaseButton :variant="viewMode === 'grid' ? 'primary' : 'ghost'" size="sm" @click="viewMode = 'grid'">
            Thẻ phòng
          </BaseButton>
          <BaseButton :variant="viewMode === 'batch' ? 'primary' : 'ghost'" size="sm" @click="viewMode = 'batch'">
            Ghi nhanh
          </BaseButton>
        </div>
      </div>

      <!-- TRẠNG THÁI LOADING -->
      <section v-if="loading" class="rounded-app-lg border border-app-border bg-app-surface p-10 text-center text-app-muted">
        Đang tải dữ liệu thật...
      </section>

      <!-- VIEW 1: DANH SÁCH (ARTICLE ROW STYLE Y HỆT TRANG HÓA ĐƠN) -->
      <section v-else-if="viewMode === 'list'" class="grid gap-4">
        <article
          v-for="item in filteredRooms"
          :key="item.room.id"
          class="grid gap-4 rounded-app-lg border border-app-border bg-app-surface p-5 lg:grid-cols-[1.2fr_1.2fr_1fr_auto_auto] lg:items-center"
        >
          <div>
            <strong class="text-app-ink">Phòng {{ item.room.roomNumber }}</strong>
            <p class="mt-1 text-sm text-app-muted">
              Tòa {{ item.room.buildingCode }} · {{ item.meter ? item.meter.meterCode : 'Chưa gắn công tơ' }}
            </p>
          </div>

          <div>
            <p class="text-xs text-app-muted">Chỉ số cũ → mới ({{ formatMonthVi(selectedMonth) }})</p>
            <p class="font-semibold text-app-ink font-mono">
              {{ formatNumber(item.baselineValue) }} →
              <span v-if="item.reading" class="font-bold text-emerald-600 dark:text-emerald-400">
                {{ formatNumber(item.reading.currentValue) }}
              </span>
              <span v-else class="text-app-muted italic">Chưa ghi</span>
            </p>
          </div>

          <div>
            <p class="text-xs text-app-muted">Tiêu thụ / Thành tiền</p>
            <p class="font-bold text-app-ink">
              <span v-if="item.reading">{{ formatNumber(item.consumption) }} kWh · {{ money(item.cost) }}</span>
              <span v-else class="text-app-muted">—</span>
            </p>
          </div>

          <div>
            <BaseBadge :tone="item.status === 'RECORDED' ? 'success' : item.status === 'PENDING' ? 'warning' : 'neutral'">
              {{ item.status === 'RECORDED' ? 'Đã ghi số' : item.status === 'PENDING' ? 'Chưa ghi' : 'Chưa có CT' }}
            </BaseBadge>
            <span v-if="item.isAbnormal" class="ml-2 text-xs font-bold text-rose-500">⚠️ Tiêu thụ cao</span>
          </div>

          <div class="flex items-center justify-end gap-2">
            <BaseButton
              v-if="item.meter"
              size="sm"
              :variant="item.status === 'PENDING' ? 'primary' : 'secondary'"
              @click="openRecordModal(item)"
            >
              {{ item.status === 'PENDING' ? 'Nhập chỉ số' : 'Sửa chỉ số' }}
            </BaseButton>
            <BaseButton
              v-else
              size="sm"
              variant="secondary"
              @click="openCreateMeterModal(item.room)"
            >
              Gắn công tơ
            </BaseButton>
            <BaseButton
              v-if="item.meter"
              size="sm"
              variant="ghost"
              @click="openHistoryModal(item)"
            >
              Lịch sử
            </BaseButton>
          </div>
        </article>

        <p v-if="!filteredRooms.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">
          Không có phòng nào phù hợp với bộ lọc hiện tại.
        </p>
      </section>

      <!-- VIEW 2: THẺ PHÒNG (GRID) -->
      <section v-else-if="viewMode === 'grid'" class="grid gap-4 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4">
        <article
          v-for="item in filteredRooms"
          :key="item.room.id"
          class="flex flex-col justify-between rounded-app-lg border border-app-border bg-app-surface p-5 shadow-xs transition-all hover:shadow-md"
        >
          <div>
            <div class="flex items-start justify-between gap-2">
              <div>
                <span class="font-mono text-xs font-bold uppercase tracking-wider text-app-muted">
                  Tòa {{ item.room.buildingCode }}
                </span>
                <h3 class="font-display text-xl font-bold text-app-ink">
                  Phòng {{ item.room.roomNumber }}
                </h3>
              </div>
              <BaseBadge :tone="item.status === 'RECORDED' ? 'success' : item.status === 'PENDING' ? 'warning' : 'neutral'">
                {{ item.status === 'RECORDED' ? 'Đã ghi' : item.status === 'PENDING' ? 'Chưa ghi' : 'Chưa có CT' }}
              </BaseBadge>
            </div>

            <div class="mt-3.5 rounded-app-md bg-app-bg p-3.5 text-xs">
              <div v-if="item.meter" class="flex items-center justify-between">
                <span class="text-app-muted">Mã công tơ:</span>
                <span class="font-mono font-bold text-app-ink">{{ item.meter.meterCode }}</span>
              </div>
              <div v-else class="text-center py-2 text-app-muted">
                Phòng này chưa được gán công tơ
              </div>

              <template v-if="item.meter">
                <div class="mt-2 flex items-center justify-between border-t border-app-border pt-2">
                  <span class="text-app-muted">Chỉ số cũ:</span>
                  <span class="font-mono font-bold text-app-ink">{{ formatNumber(item.baselineValue) }}</span>
                </div>
                <div class="mt-1 flex items-center justify-between">
                  <span class="text-app-muted">Chỉ số mới:</span>
                  <span v-if="item.reading" class="font-mono font-bold text-emerald-600 dark:text-emerald-400">
                    {{ formatNumber(item.reading.currentValue) }}
                  </span>
                  <span v-else class="text-app-muted italic">—</span>
                </div>
                <div v-if="item.reading" class="mt-2 flex items-center justify-between border-t border-app-border pt-2">
                  <span class="font-bold text-app-ink">Tiêu thụ:</span>
                  <div class="text-right">
                    <span class="font-mono text-sm font-bold text-app-ink">
                      {{ formatNumber(item.consumption) }} kWh
                    </span>
                    <p class="text-[11px] text-app-muted font-semibold">≈ {{ money(item.cost) }}</p>
                  </div>
                </div>
                <div v-if="item.isAbnormal" class="mt-2 rounded-lg bg-rose-500/10 px-2 py-1 text-[11px] font-bold text-rose-500">
                  ⚠️ Tiêu thụ cao bất thường
                </div>
              </template>
            </div>
          </div>

          <div class="mt-4 flex items-center justify-between gap-2 border-t border-app-border pt-3">
            <BaseButton
              v-if="item.meter"
              variant="ghost"
              size="sm"
              @click="openHistoryModal(item)"
            >
              Lịch sử
            </BaseButton>
            <div v-else />

            <BaseButton
              v-if="item.status === 'PENDING'"
              variant="primary"
              size="sm"
              @click="openRecordModal(item)"
            >
              Nhập chỉ số
            </BaseButton>
            <BaseButton
              v-else-if="item.status === 'RECORDED'"
              variant="secondary"
              size="sm"
              @click="openRecordModal(item)"
            >
              Sửa số
            </BaseButton>
            <BaseButton
              v-else
              variant="secondary"
              size="sm"
              @click="openCreateMeterModal(item.room)"
            >
              Gắn công tơ
            </BaseButton>
          </div>
        </article>

        <p v-if="!filteredRooms.length" class="col-span-full rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">
          Không có phòng nào phù hợp với bộ lọc hiện tại.
        </p>
      </section>

      <!-- VIEW 3: GHI NHANH LIÊN TỤC (BATCH ENTRY) -->
      <section v-else-if="viewMode === 'batch'" class="space-y-4">
        <div class="rounded-app-lg border border-app-border bg-app-surface p-4">
          <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h3 class="font-display font-bold text-app-ink text-base">
                Chế độ ghi nhanh chỉ số điện
              </h3>
              <p class="text-xs text-app-muted">
                Nhập chỉ số mới cho từng phòng và nhấn <strong>Lưu phòng này</strong> hoặc phím Enter.
              </p>
            </div>
            <div class="text-xs font-bold text-app-primary">
              Còn {{ stats.pendingCount }} phòng cần ghi trong kỳ {{ formatMonthVi(selectedMonth) }}
            </div>
          </div>
        </div>

        <div class="grid gap-3">
          <div
            v-for="item in filteredRooms.filter((i) => i.status === 'PENDING' && i.meter)"
            :key="item.room.id"
            class="flex flex-col gap-3 rounded-app-lg border border-app-border bg-app-surface p-4 sm:flex-row sm:items-center sm:justify-between"
          >
            <div class="min-w-44">
              <span class="text-xs font-semibold text-app-muted">Tòa {{ item.room.buildingCode }}</span>
              <h4 class="font-display text-lg font-bold text-app-ink">Phòng {{ item.room.roomNumber }}</h4>
              <p class="font-mono text-xs text-app-muted">{{ item.meter?.meterCode }}</p>
            </div>

            <div class="rounded-app-md bg-app-bg px-3 py-2 text-center">
              <span class="block text-xs text-app-muted">Chỉ số cũ</span>
              <strong class="font-mono text-base text-app-ink">{{ formatNumber(item.baselineValue) }}</strong>
            </div>

            <div v-if="batchInputs[item.meter!.id]" class="flex flex-1 flex-wrap items-center gap-3">
              <div class="w-36">
                <BaseInput
                  :id="`batch-input-${item.meter!.id}`"
                  v-model="batchInputs[item.meter!.id].currentValue"
                  type="number"
                  placeholder="Nhập số mới..."
                  @keyup.enter="submitBatchItem(item)"
                />
              </div>

              <div class="min-w-28 text-sm">
                <template v-if="batchInputs[item.meter!.id].currentValue">
                  <span class="text-xs text-app-muted">Tiêu thụ:</span>
                  <strong class="block font-mono text-app-primary">
                    {{ Number(batchInputs[item.meter!.id].currentValue) - item.baselineValue }} kWh
                  </strong>
                </template>
              </div>

              <div class="flex-1 min-w-36">
                <BaseInput
                  :id="`batch-note-${item.meter!.id}`"
                  v-model="batchInputs[item.meter!.id].note"
                  placeholder="Ghi chú (nếu có)..."
                  @keyup.enter="submitBatchItem(item)"
                />
              </div>

              <BaseButton
                variant="primary"
                size="sm"
                :loading="batchInputs[item.meter!.id].saving"
                @click="submitBatchItem(item)"
              >
                Lưu phòng này
              </BaseButton>
            </div>
          </div>

          <div
            v-if="!filteredRooms.filter((i) => i.status === 'PENDING' && i.meter).length"
            class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted"
          >
            <h3 class="font-display text-base font-bold text-app-ink">
              Tất cả các phòng đều đã được ghi chỉ số trong kỳ này.
            </h3>
            <p class="mt-1 text-xs text-app-muted">
              Bạn có thể chuyển sang trang <strong>Hóa đơn &amp; Thanh toán</strong> để phát hành hóa đơn.
            </p>
          </div>
        </div>
      </section>
    </main>

    <!-- MODAL GHI / SỬA CHỈ SỐ ĐIỆN CHO PHÒNG -->
    <BaseModal
      :model-value="dialogMode === 'reading'"
      :title="editingReadingId ? `Chỉnh sửa chỉ số điện · ${readingForm.roomLabel}` : `Ghi chỉ số điện · ${readingForm.roomLabel}`"
      @update:model-value="dialogMode = ''"
    >
      <form class="grid gap-4" @submit.prevent="submitReading">
        <div class="grid gap-4 sm:grid-cols-2">
          <div class="rounded-app-md bg-app-bg p-3.5">
            <span class="text-xs font-semibold text-app-muted">Kỳ ghi số:</span>
            <p class="font-display text-base font-bold text-app-ink">
              {{ formatMonthVi(readingForm.billingPeriod) }}
            </p>
            <p class="font-mono text-xs text-app-muted">Mã công tơ: {{ readingForm.meterCode }}</p>
          </div>

          <div class="rounded-app-md bg-app-bg p-3.5">
            <span class="text-xs font-semibold text-app-muted">Chỉ số kỳ trước:</span>
            <p class="font-mono text-2xl font-bold text-app-ink">
              {{ formatNumber(readingForm.previousValue) }} <span class="text-xs font-normal text-app-muted">kWh</span>
            </p>
          </div>
        </div>

        <div>
          <BaseLabel for-id="reading-current-val" required>Chỉ số mới trên mặt công tơ</BaseLabel>
          <BaseInput
            id="reading-current-val"
            v-model="readingForm.currentValue"
            type="number"
            placeholder="Ví dụ: 1350"
            :invalid="isReadingInvalid"
          />
        </div>

        <!-- Real-time Preview tính toán -->
        <div
          v-if="calculatedConsumption !== null"
          class="rounded-app-md border p-4 transition-all"
          :class="isReadingInvalid ? 'border-rose-300 bg-rose-50/50 dark:border-rose-800 dark:bg-rose-950/20' : 'border-app-border bg-app-bg'"
        >
          <div v-if="isReadingInvalid" class="text-xs font-bold text-rose-500">
            ⚠️ Lỗi: Chỉ số mới nhỏ hơn chỉ số kỳ trước ({{ readingForm.previousValue }}).
            Nếu công tơ vừa thay mới hoặc reset về 0, hãy đánh dấu chọn bên dưới.
          </div>
          <div v-else class="grid grid-cols-2 gap-4">
            <div>
              <span class="text-xs text-app-muted">Số điện tiêu thụ:</span>
              <p class="font-mono text-xl font-bold text-app-primary">
                {{ formatNumber(calculatedConsumption) }} kWh
              </p>
            </div>
            <div>
              <span class="text-xs text-app-muted">Thành tiền tạm tính:</span>
              <p class="font-mono text-xl font-bold text-emerald-600 dark:text-emerald-400">
                {{ money(calculatedCost) }}
              </p>
            </div>
          </div>
        </div>

        <div>
          <BaseCheckbox
            id="reading-reset-check"
            v-model="readingForm.resetRecorded"
            label="Công tơ vừa reset về 0 hoặc mới thay thế đồng hồ"
          />
        </div>

        <div>
          <BaseLabel for-id="reading-note-field">Ghi chú vận hành</BaseLabel>
          <BaseInput
            id="reading-note-field"
            v-model="readingForm.note"
            placeholder="Ví dụ: Sinh viên nghỉ hè, hoặc phòng sử dụng thiết bị công suất cao..."
          />
        </div>

        <div class="mt-2 flex justify-end gap-2 border-t border-app-border pt-4">
          <BaseButton variant="secondary" type="button" @click="dialogMode = ''">
            Hủy
          </BaseButton>
          <BaseButton variant="primary" type="submit" :loading="saving" :disabled="isReadingInvalid">
            {{ editingReadingId ? 'Cập nhật chỉ số' : 'Lưu chỉ số' }}
          </BaseButton>
        </div>
      </form>
    </BaseModal>

    <!-- MODAL GẮN / SỬA CÔNG TƠ CHO PHÒNG -->
    <BaseModal
      :model-value="dialogMode === 'meter'"
      :title="editingMeterId ? 'Chỉnh sửa thông tin công tơ' : 'Gắn công tơ mới cho phòng'"
      @update:model-value="dialogMode = ''"
    >
      <form class="grid gap-4" @submit.prevent="submitMeter">
        <div>
          <BaseLabel for-id="meter-room-select" required>Chọn phòng</BaseLabel>
          <BaseSelect
            id="meter-room-select"
            v-model="meterForm.roomId"
            :options="rooms.map((r) => ({ value: r.id, label: `${r.buildingCode} - Phòng ${r.roomNumber}` }))"
            :disabled="Boolean(editingMeterId)"
          />
        </div>

        <div>
          <BaseLabel for-id="meter-code-input" required>Mã công tơ (in trên mặt đồng hồ)</BaseLabel>
          <BaseInput
            id="meter-code-input"
            v-model="meterForm.meterCode"
            placeholder="Ví dụ: CT-A101-E"
          />
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <BaseLabel for-id="meter-type-select" required>Loại dịch vụ</BaseLabel>
            <BaseSelect
              id="meter-type-select"
              v-model="meterForm.utilityType"
              :options="[
                { value: 'ELECTRICITY', label: 'Điện (kWh)' },
                { value: 'WATER', label: 'Nước (m3)' },
              ]"
            />
          </div>
          <div>
            <BaseLabel for-id="meter-unit-input" required>Đơn vị đo</BaseLabel>
            <BaseInput id="meter-unit-input" v-model="meterForm.unit" sample-value="Ví dụ: kWh" />
          </div>
        </div>

        <div v-if="editingMeterId">
          <BaseLabel for-id="meter-status-select" required>Trạng thái</BaseLabel>
          <BaseSelect
            id="meter-status-select"
            v-model="meterForm.status"
            :options="[
              { value: 'ACTIVE', label: 'Đang hoạt động' },
              { value: 'INACTIVE', label: 'Tạm ngưng / Hỏng hóc' },
            ]"
          />
        </div>

        <div class="mt-2 flex justify-end gap-2 border-t border-app-border pt-4">
          <BaseButton variant="secondary" type="button" @click="dialogMode = ''">
            Hủy
          </BaseButton>
          <BaseButton variant="primary" type="submit" :loading="saving">
            {{ editingMeterId ? 'Lưu thay đổi' : 'Gắn công tơ' }}
          </BaseButton>
        </div>
      </form>
    </BaseModal>

    <!-- MODAL QUẢN LÝ ĐƠN GIÁ ĐIỆN -->
    <BaseModal
      :model-value="dialogMode === 'tariff'"
      title="Cấu hình đơn giá điện áp dụng"
      @update:model-value="dialogMode = ''"
    >
      <form class="grid gap-4" @submit.prevent="submitTariff">
        <div class="rounded-app-md bg-app-bg p-3.5 text-xs text-app-muted">
          Đơn giá này được sử dụng để tự động tính tiền khi ghi chỉ số và phát hành hóa đơn nội trú cho sinh viên.
        </div>

        <div>
          <BaseLabel for-id="tariff-price-input" required>Đơn giá mỗi kWh (VNĐ)</BaseLabel>
          <BaseInput
            id="tariff-price-input"
            v-model="tariffForm.unitPrice"
            type="number"
            placeholder="Ví dụ: 2500"
          />
        </div>

        <div class="grid grid-cols-2 gap-4">
          <div>
            <BaseLabel for-id="tariff-from-date" required>Hiệu lực từ ngày</BaseLabel>
            <BaseInput id="tariff-from-date" v-model="tariffForm.effectiveFrom" type="date" />
          </div>
          <div>
            <BaseLabel for-id="tariff-to-date">Đến ngày (để trống nếu vô thời hạn)</BaseLabel>
            <BaseInput id="tariff-to-date" v-model="tariffForm.effectiveTo" type="date" />
          </div>
        </div>

        <div>
          <BaseCheckbox
            id="tariff-active-check"
            v-model="tariffForm.active"
            label="Kích hoạt áp dụng đơn giá này ngay bây giờ"
          />
        </div>

        <div class="mt-2 flex justify-end gap-2 border-t border-app-border pt-4">
          <BaseButton variant="secondary" type="button" @click="dialogMode = ''">
            Hủy
          </BaseButton>
          <BaseButton variant="primary" type="submit" :loading="saving">
            Lưu đơn giá
          </BaseButton>
        </div>
      </form>
    </BaseModal>

    <!-- MODAL XEM LỊCH SỬ CHỈ SỐ CỦA PHÒNG -->
    <BaseModal
      :model-value="dialogMode === 'history'"
      :title="`Lịch sử chỉ số điện · Phòng ${selectedRoomForHistory?.room.roomNumber} (${selectedRoomForHistory?.room.buildingCode})`"
      max-width="48rem"
      @update:model-value="dialogMode = ''"
    >
      <div v-if="selectedRoomForHistory?.meter" class="grid gap-4">
        <div class="flex items-center justify-between rounded-app-md bg-app-bg p-3 text-xs">
          <div>
            <span class="text-app-muted">Mã công tơ:</span>
            <strong class="ml-1 font-mono text-app-ink">{{ selectedRoomForHistory.meter.meterCode }}</strong>
          </div>
          <div>
            <span class="text-app-muted">Trạng thái:</span>
            <BaseBadge :tone="selectedRoomForHistory.meter.status === 'ACTIVE' ? 'success' : 'neutral'">
              {{ selectedRoomForHistory.meter.status === 'ACTIVE' ? 'Đang hoạt động' : 'Tạm ngưng' }}
            </BaseBadge>
          </div>
        </div>

        <div class="divide-y divide-app-border rounded-app-md border border-app-border bg-app-surface">
          <div
            v-for="r in readings.filter((rd) => rd.meterId === selectedRoomForHistory?.meter?.id).sort((a, b) => b.billingPeriod.localeCompare(a.billingPeriod))"
            :key="r.id"
            class="flex items-center justify-between p-3.5 text-sm"
          >
            <div>
              <strong class="text-app-ink">{{ formatMonthVi(r.billingPeriod) }}</strong>
              <p class="text-xs text-app-muted">
                {{ formatNumber(r.previousValue) }} → {{ formatNumber(r.currentValue) }}
                <span v-if="r.resetRecorded" class="text-app-primary font-semibold">(Đã reset)</span>
              </p>
            </div>
            <div class="text-right">
              <span class="font-mono font-bold text-app-primary">{{ formatNumber(r.consumption) }} kWh</span>
              <p class="text-xs text-app-muted">≈ {{ money(r.consumption * currentUnitPrice) }}</p>
            </div>
          </div>

          <div
            v-if="!readings.filter((rd) => rd.meterId === selectedRoomForHistory?.meter?.id).length"
            class="p-8 text-center text-xs text-app-muted"
          >
            Chưa có lịch sử ghi chỉ số nào cho công tơ này.
          </div>
        </div>
      </div>
    </BaseModal>
  </AppLayout>
</template>
