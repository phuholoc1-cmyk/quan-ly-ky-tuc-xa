<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import BaseCard from '@/components/base/BaseCard.vue'
import BaseField from '@/components/base/BaseField.vue'
import BaseLabel from '@/components/base/BaseLabel.vue'
import BaseModal from '@/components/base/BaseModal.vue'
import BaseSelect from '@/components/base/BaseSelect.vue'
import BaseTextarea from '@/components/base/BaseTextarea.vue'
import { useAuthStore } from '@/stores/auth'
import { useToast } from '@/composables/useToast'
import { apiErrorMessage } from '@/utils/apiError'
import { enumLabel, formatDateTimeVi, formatDateVi } from '@/utils/display'
import { facilityService, type Bed, type Room } from '@/services/facilityService'
import { billingService, type Invoice } from '@/services/billingService'
import { contractService, type Contract } from '@/services/contractService'
import { operationsService, type ReturnRequest, type TransferRequest, type Violation, type ViolationType } from '@/services/operationsService'

type Tab = 'transfer' | 'return' | 'violation'
const auth = useAuthStore()
const toast = useToast()
const isStudent = computed(() => auth.role === 'USER')
const activeTab = ref<Tab>('transfer')
const loading = ref(true)
const saving = ref(false)
const transfers = ref<TransferRequest[]>([])
const returns = ref<ReturnRequest[]>([])
const violations = ref<Violation[]>([])
const rooms = ref<Room[]>([])
const beds = ref<Bed[]>([])
const invoices = ref<Invoice[]>([])
const contracts = ref<Contract[]>([])
const selectedTransfer = ref<TransferRequest | null>(null)
const selectedReturn = ref<ReturnRequest | null>(null)
const selectedViolation = ref<Violation | null>(null)
const transferForm = reactive({ requestedRoomId: '', reason: '' })
const returnForm = reactive({ requestedReturnDate: new Date().toISOString().slice(0, 10), reason: '' })
const transferReview = reactive({ decision: 'approve', roomId: '', targetBedId: '', reviewNote: '' })
const returnReview = reactive({ decision: 'approve', inspectionNote: '', additionalCharge: '0', chargeInvoiceId: '', reviewNote: '' })
const violationForm = reactive({ userId: '', violationType: 'DISCIPLINE' as ViolationType, description: '', evidenceUrl: '', fineAmount: '0', occurredAt: new Date().toISOString().slice(0, 16), invoiceId: '' })
const violationNote = ref('')
const statusFilter = reactive({ transfer: '', return: '', violation: '' })

const roomOptions = computed(() => [{ value: '', label: 'Không yêu cầu phòng cụ thể' }, ...rooms.value.filter((room) => room.status === 'AVAILABLE').map((room) => ({ value: room.id, label: `${room.buildingCode} · Phòng ${room.roomNumber} · ${room.availableBeds} giường trống` }))])
const reviewRoomOptions = computed(() => [{ value: '', label: 'Chọn phòng đích' }, ...roomOptions.value.slice(1)])
const bedOptions = computed(() => [{ value: '', label: 'Chọn giường còn trống' }, ...beds.value.filter((bed) => bed.status === 'AVAILABLE' && bed.isUsable).map((bed) => ({ value: bed.id, label: `Giường ${bed.bedNumber}` }))])
const studentOptions = computed(() => {
  const unique = new Map<string, Contract>()
  contracts.value.filter((item) => item.status === 'ACTIVE').forEach((item) => unique.set(item.userId, item))
  return [{ value: '', label: 'Chọn sinh viên' }, ...[...unique.values()].map((item) => ({ value: item.userId, label: `${item.studentCode || 'Không MSSV'} · ${item.fullName}` }))]
})
const invoiceOptions = computed(() => [{ value: '', label: Number(violationForm.fineAmount) > 0 ? 'Chọn hóa đơn để ghi nhận tiền phạt' : 'Không gắn hóa đơn' }, ...invoices.value.filter((item) => item.userId === violationForm.userId && !['PAID', 'CANCELLED'].includes(item.status)).map((item) => ({ value: item.id, label: `${item.invoiceCode} · Còn ${money(item.remainingAmount)}` }))])
const returnInvoiceOptions = computed(() => [{ value: '', label: Number(returnReview.additionalCharge) > 0 ? 'Chọn hóa đơn để ghi nhận phụ thu' : 'Không gắn hóa đơn' }, ...invoices.value.filter((item) => item.userId === selectedReturn.value?.userId && !['PAID', 'CANCELLED'].includes(item.status)).map((item) => ({ value: item.id, label: `${item.invoiceCode} · Còn ${money(item.remainingAmount)}` }))])

const transferStatuses = [{ value: '', label: 'Tất cả trạng thái' }, { value: 'PENDING', label: 'Chờ duyệt' }, { value: 'APPROVED', label: 'Đã duyệt' }, { value: 'REJECTED', label: 'Đã từ chối' }]
const returnStatuses = [{ value: '', label: 'Tất cả trạng thái' }, { value: 'PENDING', label: 'Chờ kiểm tra' }, { value: 'DEBT_PENDING', label: 'Chờ hoàn tất công nợ' }, { value: 'COMPLETED', label: 'Đã hoàn tất' }, { value: 'REJECTED', label: 'Đã từ chối' }]
const violationStatuses = [{ value: '', label: 'Tất cả trạng thái' }, { value: 'RECORDED', label: 'Đã ghi nhận' }, { value: 'APPEALED', label: 'Đang khiếu nại' }, { value: 'RESOLVED', label: 'Đã xử lý' }]
const violationTypes = [{ value: 'DISCIPLINE', label: 'Vi phạm nội quy' }, { value: 'PROPERTY_DAMAGE', label: 'Hư hỏng tài sản' }, { value: 'SAFETY', label: 'An toàn' }, { value: 'NOISE', label: 'Tiếng ồn' }, { value: 'OTHER', label: 'Khác' }]

function money(value?: number) { return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(value || 0) }
function tone(status: string): 'success' | 'warning' | 'danger' | 'neutral' | 'info' {
  if (['APPROVED', 'COMPLETED', 'RESOLVED'].includes(status)) return 'success'
  if (['REJECTED'].includes(status)) return 'danger'
  if (['PENDING', 'DEBT_PENDING', 'APPEALED'].includes(status)) return 'warning'
  return 'info'
}

async function loadReferenceData() {
  const roomResult = await facilityService.getRooms({ size: 500 })
  rooms.value = roomResult?.data?.content ?? []
  if (!isStudent.value) {
    ;[invoices.value, contracts.value] = await Promise.all([billingService.invoices(), contractService.all()])
  }
}

async function loadCurrent() {
  loading.value = true
  try {
    if (activeTab.value === 'transfer') transfers.value = isStudent.value ? await operationsService.myTransfers() : await operationsService.transfers(statusFilter.transfer)
    if (activeTab.value === 'return') returns.value = isStudent.value ? await operationsService.myReturns() : await operationsService.returns(statusFilter.return)
    if (activeTab.value === 'violation') violations.value = isStudent.value ? await operationsService.myViolations() : await operationsService.violations(statusFilter.violation)
  } catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được dữ liệu vận hành.')) }
  finally { loading.value = false }
}

async function loadBeds(roomId: string) {
  transferReview.targetBedId = ''
  beds.value = []
  if (!roomId) return
  try { const result = await facilityService.getBedsByRoom(roomId); beds.value = result?.data ?? [] }
  catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được danh sách giường.')) }
}

async function createTransfer() {
  saving.value = true
  try {
    await operationsService.createTransfer({ requestedRoomId: transferForm.requestedRoomId || undefined, reason: transferForm.reason })
    transferForm.reason = ''; transferForm.requestedRoomId = ''; toast.success('Đơn chuyển phòng đã được gửi.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}
async function reviewTransfer() {
  if (!selectedTransfer.value) return
  saving.value = true
  try {
    const approved = transferReview.decision === 'approve'
    await operationsService.reviewTransfer(selectedTransfer.value.id, { approved, targetBedId: approved ? transferReview.targetBedId : undefined, reviewNote: transferReview.reviewNote || undefined })
    selectedTransfer.value = null; toast.success('Đã cập nhật đơn chuyển phòng.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}
async function createReturn() {
  saving.value = true
  try {
    await operationsService.createReturn({ requestedReturnDate: returnForm.requestedReturnDate, reason: returnForm.reason || undefined })
    returnForm.reason = ''; toast.success('Yêu cầu trả phòng đã được gửi.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}
async function reviewReturn() {
  if (!selectedReturn.value) return
  saving.value = true
  try {
    const approved = returnReview.decision === 'approve'
    await operationsService.reviewReturn(selectedReturn.value.id, { approved, inspectionNote: returnReview.inspectionNote || undefined, additionalCharge: approved ? Number(returnReview.additionalCharge) || 0 : 0, chargeInvoiceId: approved ? returnReview.chargeInvoiceId || undefined : undefined, reviewNote: returnReview.reviewNote || undefined })
    selectedReturn.value = null; toast.success('Đã cập nhật yêu cầu trả phòng.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}
async function createViolation() {
  saving.value = true
  try {
    await operationsService.createViolation({ userId: violationForm.userId, violationType: violationForm.violationType, description: violationForm.description, evidenceUrl: violationForm.evidenceUrl || undefined, fineAmount: Number(violationForm.fineAmount) || 0, occurredAt: new Date(violationForm.occurredAt).toISOString(), invoiceId: violationForm.invoiceId || undefined })
    violationForm.description = ''; violationForm.evidenceUrl = ''; violationForm.fineAmount = '0'; violationForm.invoiceId = ''; toast.success('Vi phạm đã được ghi nhận.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}
async function submitViolationAction() {
  if (!selectedViolation.value) return
  saving.value = true
  try {
    if (isStudent.value) await operationsService.appealViolation(selectedViolation.value.id, violationNote.value)
    else await operationsService.resolveViolation(selectedViolation.value.id, violationNote.value)
    selectedViolation.value = null; violationNote.value = ''; toast.success(isStudent.value ? 'Khiếu nại đã được gửi.' : 'Vi phạm đã được xử lý.'); await loadCurrent()
  } catch (cause) { toast.error(apiErrorMessage(cause)) } finally { saving.value = false }
}

function openTransfer(item: TransferRequest) { selectedTransfer.value = item; transferReview.decision = 'approve'; transferReview.roomId = item.requestedRoomId || ''; transferReview.reviewNote = ''; loadBeds(transferReview.roomId) }
function openReturn(item: ReturnRequest) { selectedReturn.value = item; returnReview.decision = 'approve'; returnReview.inspectionNote = ''; returnReview.additionalCharge = '0'; returnReview.chargeInvoiceId = ''; returnReview.reviewNote = '' }
function openViolation(item: Violation) { selectedViolation.value = item; violationNote.value = '' }

watch(activeTab, loadCurrent)
watch(() => transferReview.roomId, loadBeds)
watch(() => violationForm.userId, () => { violationForm.invoiceId = '' })
onMounted(async () => { try { await loadReferenceData() } catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được dữ liệu tham chiếu.')) } await loadCurrent() })
</script>

<template>
  <AppLayout>
    <main class="mx-auto w-full max-w-[1450px] p-5 sm:p-7 lg:p-10">
      <header class="mb-7">
        <p class="font-mono text-xs font-bold uppercase tracking-[0.2em] text-app-primary">Vận hành nội trú</p>
        <h1 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-app-ink sm:text-5xl">Chuyển phòng, trả phòng & vi phạm</h1>
        <p class="mt-2 text-app-muted">{{ isStudent ? 'Gửi yêu cầu và theo dõi toàn bộ tiến trình xử lý.' : 'Kiểm tra, phê duyệt và lưu vết các nghiệp vụ nội trú.' }}</p>
      </header>

      <nav class="mb-6 grid gap-2 rounded-app-lg border border-app-border bg-app-surface p-2 sm:grid-cols-3" aria-label="Nhóm nghiệp vụ">
        <BaseButton :variant="activeTab === 'transfer' ? 'primary' : 'ghost'" @click="activeTab = 'transfer'">Chuyển phòng</BaseButton>
        <BaseButton :variant="activeTab === 'return' ? 'primary' : 'ghost'" @click="activeTab = 'return'">Trả phòng</BaseButton>
        <BaseButton :variant="activeTab === 'violation' ? 'primary' : 'ghost'" @click="activeTab = 'violation'">Vi phạm</BaseButton>
      </nav>

      <section v-if="activeTab === 'transfer'">
        <BaseCard v-if="isStudent" class="mb-6 !p-5 sm:!p-6"><h2 class="mb-5 text-xl font-bold text-app-ink">Đăng ký chuyển phòng</h2><form class="grid gap-4 lg:grid-cols-2 lg:items-end" @submit.prevent="createTransfer"><div><BaseLabel for-id="transfer-room">Phòng mong muốn</BaseLabel><BaseSelect id="transfer-room" v-model="transferForm.requestedRoomId" :options="roomOptions" /></div><div class="lg:row-span-2"><BaseLabel for-id="transfer-reason" required>Lý do chuyển phòng</BaseLabel><BaseTextarea id="transfer-reason" v-model="transferForm.reason" :rows="4" placeholder="Mô tả lý do và nhu cầu cần hỗ trợ" /></div><BaseButton type="submit" :loading="saving" :disabled="!transferForm.reason.trim()">Gửi đơn chuyển phòng</BaseButton></form></BaseCard>
        <BaseCard v-else class="mb-6 grid gap-4 !p-5 sm:grid-cols-[1fr_auto] sm:items-end"><div><BaseLabel for-id="transfer-filter">Trạng thái</BaseLabel><BaseSelect id="transfer-filter" v-model="statusFilter.transfer" :options="transferStatuses" /></div><BaseButton @click="loadCurrent">Lọc danh sách</BaseButton></BaseCard>
        <div class="grid gap-4"><article v-for="item in transfers" :key="item.id" class="grid gap-4 rounded-app-lg border border-app-border bg-app-surface p-5 lg:grid-cols-[1.2fr_1fr_auto] lg:items-center"><div><div class="flex flex-wrap items-center gap-2"><strong class="text-app-ink">{{ item.requestCode }} · {{ item.studentName }}</strong><BaseBadge :tone="tone(item.status)">{{ enumLabel(item.status) }}</BaseBadge></div><p class="mt-1 text-sm text-app-muted">{{ item.studentCode || 'Không MSSV' }} · Gửi {{ formatDateTimeVi(item.createdAt) }}</p><p class="mt-3 text-sm text-app-ink">{{ item.reason }}</p></div><div class="text-sm text-app-muted"><p>Từ phòng: <strong class="text-app-ink">{{ item.fromRoomNumber }}</strong></p><p>Mong muốn: <strong class="text-app-ink">{{ item.requestedRoomNumber || 'Quản lý sắp xếp' }}</strong></p><p v-if="item.targetRoomNumber">Đã xếp: <strong class="text-app-ink">Phòng {{ item.targetRoomNumber }} · Giường {{ item.targetBedNumber }}</strong></p><p v-if="item.reviewNote" class="mt-2">Phản hồi: {{ item.reviewNote }}</p></div><BaseButton v-if="!isStudent && item.status === 'PENDING'" size="sm" @click="openTransfer(item)">Xử lý đơn</BaseButton></article><p v-if="!loading && !transfers.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">Chưa có đơn chuyển phòng phù hợp.</p></div>
      </section>

      <section v-if="activeTab === 'return'">
        <BaseCard v-if="isStudent" class="mb-6 !p-5 sm:!p-6"><h2 class="mb-5 text-xl font-bold text-app-ink">Đăng ký trả phòng</h2><form class="grid gap-4 lg:grid-cols-2 lg:items-end" @submit.prevent="createReturn"><BaseField id="return-date" v-model="returnForm.requestedReturnDate" type="date" label="Ngày dự kiến trả phòng" required /><div class="lg:row-span-2"><BaseLabel for-id="return-reason">Ghi chú</BaseLabel><BaseTextarea id="return-reason" v-model="returnForm.reason" :rows="4" placeholder="Thông tin bàn giao hoặc yêu cầu hỗ trợ" /></div><BaseButton type="submit" :loading="saving" :disabled="!returnForm.requestedReturnDate">Gửi yêu cầu trả phòng</BaseButton></form></BaseCard>
        <BaseCard v-else class="mb-6 grid gap-4 !p-5 sm:grid-cols-[1fr_auto] sm:items-end"><div><BaseLabel for-id="return-filter">Trạng thái</BaseLabel><BaseSelect id="return-filter" v-model="statusFilter.return" :options="returnStatuses" /></div><BaseButton @click="loadCurrent">Lọc danh sách</BaseButton></BaseCard>
        <div class="grid gap-4"><article v-for="item in returns" :key="item.id" class="grid gap-4 rounded-app-lg border border-app-border bg-app-surface p-5 lg:grid-cols-[1.2fr_1fr_auto] lg:items-center"><div><div class="flex flex-wrap items-center gap-2"><strong class="text-app-ink">{{ item.requestCode }} · {{ item.studentName }}</strong><BaseBadge :tone="tone(item.status)">{{ enumLabel(item.status) }}</BaseBadge></div><p class="mt-1 text-sm text-app-muted">Phòng {{ item.roomNumber }} · Hợp đồng {{ item.contractCode }}</p><p v-if="item.reason" class="mt-3 text-sm text-app-ink">{{ item.reason }}</p></div><div class="text-sm text-app-muted"><p>Ngày trả dự kiến: <strong class="text-app-ink">{{ formatDateVi(item.requestedReturnDate) }}</strong></p><p>Công nợ hiện tại: <strong class="text-app-ink">{{ money(item.outstandingDebt) }}</strong></p><p v-if="item.inspectionNote">Kiểm tra phòng: {{ item.inspectionNote }}</p><p v-if="item.reviewNote">Phản hồi: {{ item.reviewNote }}</p></div><BaseButton v-if="!isStudent && ['PENDING', 'DEBT_PENDING'].includes(item.status)" size="sm" @click="openReturn(item)">Kiểm tra & xử lý</BaseButton></article><p v-if="!loading && !returns.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">Chưa có yêu cầu trả phòng phù hợp.</p></div>
      </section>

      <section v-if="activeTab === 'violation'">
        <BaseCard v-if="!isStudent" class="mb-6 !p-5 sm:!p-6"><h2 class="mb-5 text-xl font-bold text-app-ink">Ghi nhận vi phạm</h2><form class="grid gap-4 md:grid-cols-2 xl:grid-cols-3" @submit.prevent="createViolation"><div><BaseLabel for-id="violation-user" required>Sinh viên</BaseLabel><BaseSelect id="violation-user" v-model="violationForm.userId" :options="studentOptions" /></div><div><BaseLabel for-id="violation-type" required>Loại vi phạm</BaseLabel><BaseSelect id="violation-type" v-model="violationForm.violationType" :options="violationTypes" /></div><BaseField id="violation-time" v-model="violationForm.occurredAt" type="datetime-local" label="Thời điểm xảy ra" required /><BaseField id="violation-fine" v-model="violationForm.fineAmount" type="number" label="Tiền phạt" /><div><BaseLabel for-id="violation-invoice">Hóa đơn ghi nhận</BaseLabel><BaseSelect id="violation-invoice" v-model="violationForm.invoiceId" :options="invoiceOptions" /></div><BaseField id="violation-evidence" v-model="violationForm.evidenceUrl" label="Liên kết bằng chứng" placeholder="https://..." /><div class="md:col-span-2 xl:col-span-3"><BaseLabel for-id="violation-description" required>Nội dung vi phạm</BaseLabel><BaseTextarea id="violation-description" v-model="violationForm.description" :rows="3" /></div><BaseButton type="submit" :loading="saving" :disabled="!violationForm.userId || !violationForm.description.trim() || (Number(violationForm.fineAmount) > 0 && !violationForm.invoiceId)">Ghi nhận vi phạm</BaseButton></form></BaseCard>
        <BaseCard v-if="!isStudent" class="mb-6 grid gap-4 !p-5 sm:grid-cols-[1fr_auto] sm:items-end"><div><BaseLabel for-id="violation-filter">Trạng thái</BaseLabel><BaseSelect id="violation-filter" v-model="statusFilter.violation" :options="violationStatuses" /></div><BaseButton @click="loadCurrent">Lọc danh sách</BaseButton></BaseCard>
        <div class="grid gap-4"><article v-for="item in violations" :key="item.id" class="grid gap-4 rounded-app-lg border border-app-border bg-app-surface p-5 lg:grid-cols-[1.2fr_1fr_auto] lg:items-center"><div><div class="flex flex-wrap items-center gap-2"><strong class="text-app-ink">{{ item.violationCode }} · {{ item.studentName }}</strong><BaseBadge :tone="tone(item.status)">{{ enumLabel(item.status) }}</BaseBadge></div><p class="mt-1 text-sm text-app-muted">{{ enumLabel(item.violationType) }} · {{ formatDateTimeVi(item.occurredAt) }}</p><p class="mt-3 text-sm text-app-ink">{{ item.description }}</p></div><div class="text-sm text-app-muted"><p>Tiền phạt: <strong class="text-app-ink">{{ money(item.fineAmount) }}</strong></p><p>Người ghi nhận: {{ item.recordedByName }}</p><p v-if="item.appealReason" class="mt-2">Khiếu nại: {{ item.appealReason }}</p><p v-if="item.resolutionNote" class="mt-2">Kết quả: {{ item.resolutionNote }}</p></div><BaseButton v-if="isStudent && item.status === 'RECORDED'" size="sm" @click="openViolation(item)">Gửi khiếu nại</BaseButton><BaseButton v-if="!isStudent && item.status !== 'RESOLVED'" size="sm" @click="openViolation(item)">Xử lý vi phạm</BaseButton></article><p v-if="!loading && !violations.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">Chưa có vi phạm phù hợp.</p></div>
      </section>

      <p v-if="loading" class="mt-5 rounded-app-lg border border-app-border bg-app-surface p-8 text-center text-app-muted">Đang tải dữ liệu...</p>
    </main>

    <BaseModal :model-value="Boolean(selectedTransfer)" title="Xử lý đơn chuyển phòng" @update:model-value="selectedTransfer = null"><form class="grid gap-4" @submit.prevent="reviewTransfer"><div><BaseLabel for-id="transfer-decision" required>Quyết định</BaseLabel><BaseSelect id="transfer-decision" v-model="transferReview.decision" :options="[{ value: 'approve', label: 'Duyệt chuyển phòng' }, { value: 'reject', label: 'Từ chối đơn' }]" /></div><template v-if="transferReview.decision === 'approve'"><div><BaseLabel for-id="target-room" required>Phòng đích</BaseLabel><BaseSelect id="target-room" v-model="transferReview.roomId" :options="reviewRoomOptions" /></div><div><BaseLabel for-id="target-bed" required>Giường đích</BaseLabel><BaseSelect id="target-bed" v-model="transferReview.targetBedId" :options="bedOptions" /></div></template><div><BaseLabel for-id="transfer-note">Phản hồi</BaseLabel><BaseTextarea id="transfer-note" v-model="transferReview.reviewNote" :rows="3" /></div><BaseButton type="submit" block :loading="saving" :disabled="transferReview.decision === 'approve' && !transferReview.targetBedId">Lưu kết quả</BaseButton></form></BaseModal>

    <BaseModal :model-value="Boolean(selectedReturn)" title="Kiểm tra và xử lý trả phòng" @update:model-value="selectedReturn = null"><form class="grid gap-4" @submit.prevent="reviewReturn"><div><BaseLabel for-id="return-decision" required>Quyết định</BaseLabel><BaseSelect id="return-decision" v-model="returnReview.decision" :options="[{ value: 'approve', label: 'Chấp nhận trả phòng' }, { value: 'reject', label: 'Từ chối yêu cầu' }]" /></div><template v-if="returnReview.decision === 'approve'"><div><BaseLabel for-id="inspection-note">Biên bản kiểm tra phòng</BaseLabel><BaseTextarea id="inspection-note" v-model="returnReview.inspectionNote" :rows="3" /></div><BaseField id="additional-charge" v-model="returnReview.additionalCharge" type="number" label="Phụ thu hư hỏng" /><div><BaseLabel for-id="return-invoice">Hóa đơn ghi nhận phụ thu</BaseLabel><BaseSelect id="return-invoice" v-model="returnReview.chargeInvoiceId" :options="returnInvoiceOptions" /></div></template><div><BaseLabel for-id="return-note">Phản hồi</BaseLabel><BaseTextarea id="return-note" v-model="returnReview.reviewNote" :rows="3" /></div><BaseButton type="submit" block :loading="saving" :disabled="returnReview.decision === 'approve' && Number(returnReview.additionalCharge) > 0 && !returnReview.chargeInvoiceId">Lưu kết quả</BaseButton></form></BaseModal>

    <BaseModal :model-value="Boolean(selectedViolation)" :title="isStudent ? 'Gửi khiếu nại' : 'Xử lý vi phạm'" @update:model-value="selectedViolation = null"><form class="grid gap-4" @submit.prevent="submitViolationAction"><div><BaseLabel for-id="violation-note" required>{{ isStudent ? 'Lý do khiếu nại' : 'Kết quả xử lý' }}</BaseLabel><BaseTextarea id="violation-note" v-model="violationNote" :rows="5" /></div><BaseButton type="submit" block :loading="saving" :disabled="!violationNote.trim()">{{ isStudent ? 'Gửi khiếu nại' : 'Hoàn tất xử lý' }}</BaseButton></form></BaseModal>
  </AppLayout>
</template>
