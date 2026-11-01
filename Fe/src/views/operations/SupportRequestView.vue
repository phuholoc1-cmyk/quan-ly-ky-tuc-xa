<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import BaseCard from '@/components/base/BaseCard.vue'
import BaseField from '@/components/base/BaseField.vue'
import BaseFileInput from '@/components/base/BaseFileInput.vue'
import BaseLabel from '@/components/base/BaseLabel.vue'
import BaseModal from '@/components/base/BaseModal.vue'
import BaseSelect from '@/components/base/BaseSelect.vue'
import BaseTextarea from '@/components/base/BaseTextarea.vue'
import { useAuthStore } from '@/stores/auth'
import { useToast } from '@/composables/useToast'
import { apiErrorMessage } from '@/utils/apiError'
import { showFormFeedback } from '@/composables/useApiFeedback'
import { formatDateTimeVi } from '@/utils/display'
import { supportRequestService, type RequestPriority, type RequestStatus, type RequestType, type SupportRequest } from '@/services/supportRequestService'

const auth = useAuthStore()
const toast = useToast()
const loading = ref(true)
const saving = ref(false)
const types = ref<RequestType[]>([])
const requests = ref<SupportRequest[]>([])
const attachment = ref<File | null>(null)
const createdRequest = ref<SupportRequest | null>(null)
const attachmentInputKey = ref(0)
const selected = ref<SupportRequest | null>(null)
const filter = reactive({ keyword: '', status: '', priority: '' })
const createForm = reactive({ requestTypeCode: '', title: '', description: '', priority: 'NORMAL' as RequestPriority })
const processForm = reactive({ status: 'PROCESSING' as RequestStatus, resolutionNote: '' })
const isStudent = computed(() => auth.role === 'USER')
const typeOptions = computed(() => types.value.map((item) => ({ value: item.code, label: item.name })))

const statusOptions = [
  { value: '', label: 'Tất cả trạng thái' }, { value: 'PENDING', label: 'Chờ tiếp nhận' },
  { value: 'PROCESSING', label: 'Đang xử lý' }, { value: 'RESOLVED', label: 'Đã giải quyết' },
  { value: 'REJECTED', label: 'Đã từ chối' },
]
const priorityOptions = [
  { value: '', label: 'Tất cả mức độ' }, { value: 'LOW', label: 'Thấp' },
  { value: 'NORMAL', label: 'Bình thường' }, { value: 'HIGH', label: 'Cao' }, { value: 'URGENT', label: 'Khẩn cấp' },
]

function statusLabel(value: RequestStatus) { return ({ PENDING: 'Chờ tiếp nhận', PROCESSING: 'Đang xử lý', RESOLVED: 'Đã giải quyết', REJECTED: 'Đã từ chối' } as Record<string, string>)[value] }
function priorityLabel(value: RequestPriority) { return ({ LOW: 'Thấp', NORMAL: 'Bình thường', HIGH: 'Cao', URGENT: 'Khẩn cấp' } as Record<string, string>)[value] }
function tone(value: string): 'success' | 'warning' | 'danger' | 'neutral' | 'info' {
  if (value === 'RESOLVED') return 'success'
  if (value === 'REJECTED' || value === 'URGENT') return 'danger'
  if (value === 'PROCESSING' || value === 'HIGH') return 'warning'
  if (value === 'PENDING') return 'info'
  return 'neutral'
}

async function load() {
  loading.value = true
  try {
    types.value = await supportRequestService.types()
    if (!createForm.requestTypeCode) createForm.requestTypeCode = types.value[0]?.code || ''
    requests.value = isStudent.value
      ? await supportRequestService.mine()
      : await supportRequestService.all({ status: filter.status || undefined, priority: filter.priority || undefined, keyword: filter.keyword || undefined })
  } catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được danh sách yêu cầu.')) }
  finally { loading.value = false }
}

async function createRequest() {
  saving.value = true
  try {
    createdRequest.value ??= await supportRequestService.create(createForm)
    if (attachment.value) await supportRequestService.upload(createdRequest.value.id, attachment.value)
    createForm.title = ''
    createForm.description = ''
    createForm.priority = 'NORMAL'
    attachment.value = null
    attachmentInputKey.value += 1
    createdRequest.value = null
    toast.success('Yêu cầu đã được gửi đến bộ phận quản lý.', 'Đã gửi')
    await load()
  } catch (cause) {
    if (createdRequest.value) {
      const message = `Yêu cầu ${createdRequest.value.requestCode} đã được gửi, nhưng tệp đính kèm chưa tải lên được. Hãy chọn lại tệp rồi gửi lại tệp; không cần tạo yêu cầu mới.`
      await showFormFeedback(message, { file: apiErrorMessage(cause, 'Chưa tải được tệp đính kèm. Hãy chọn lại và thử sau.') })
      toast.warning(message, 'Đã gửi yêu cầu, còn thiếu tệp')
    } else toast.error(apiErrorMessage(cause))
  }
  finally { saving.value = false }
}

function openProcess(item: SupportRequest) {
  selected.value = item
  processForm.status = item.status === 'PENDING' ? 'PROCESSING' : 'RESOLVED'
  processForm.resolutionNote = item.resolutionNote || ''
}

async function processRequest() {
  if (!selected.value) return
  saving.value = true
  try {
    await supportRequestService.process(selected.value.id, processForm)
    selected.value = null
    toast.success('Trạng thái yêu cầu đã được cập nhật.')
    await load()
  } catch (cause) { toast.error(apiErrorMessage(cause)) }
  finally { saving.value = false }
}

async function reopen(item: SupportRequest) {
  try { await supportRequestService.reopen(item.id); toast.success('Yêu cầu đã được mở lại.'); await load() }
  catch (cause) { toast.error(apiErrorMessage(cause)) }
}

async function download(item: SupportRequest['attachments'][number]) {
  try { await supportRequestService.download(item) }
  catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được tệp đính kèm.')) }
}

onMounted(load)
</script>

<template>
  <AppLayout>
    <main class="mx-auto w-full max-w-[1450px] p-5 sm:p-7 lg:p-10">
      <header class="mb-7">
        <p class="font-mono text-xs font-bold uppercase tracking-[0.2em] text-app-primary">Vận hành nội trú</p>
        <h1 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-app-ink sm:text-5xl">Yêu cầu & Sự cố</h1>
        <p class="mt-2 text-app-muted">{{ isStudent ? 'Gửi yêu cầu, đính kèm bằng chứng và theo dõi tiến độ xử lý.' : 'Tiếp nhận, xử lý và phản hồi yêu cầu của sinh viên.' }}</p>
      </header>

      <section v-if="isStudent" class="mb-7 grid gap-6 xl:grid-cols-[0.8fr_1.2fr]">
        <BaseCard class="!p-5 sm:!p-6">
          <h2 class="mb-5 text-xl font-bold text-app-ink">Gửi yêu cầu mới</h2>
          <form class="grid gap-4" @submit.prevent="createRequest">
            <p v-if="createdRequest" class="rounded-app-md border border-app-border bg-app-bg p-3 text-sm text-app-ink">Yêu cầu {{ createdRequest.requestCode }} đã được gửi. Bạn có thể gửi lại tệp đính kèm hoặc bỏ tệp để hoàn tất.</p>
            <div><BaseLabel for-id="request-type" required>Loại yêu cầu</BaseLabel><BaseSelect id="request-type" v-model="createForm.requestTypeCode" :options="typeOptions" :disabled="Boolean(createdRequest)" /></div>
            <BaseField id="request-title" v-model="createForm.title" :disabled="Boolean(createdRequest)" label="Tiêu đề" placeholder="Mô tả ngắn vấn đề" required />
            <div><BaseLabel for-id="request-priority" required>Mức độ</BaseLabel><BaseSelect id="request-priority" v-model="createForm.priority" :options="priorityOptions.slice(1)" :disabled="Boolean(createdRequest)" /></div>
            <div><BaseLabel for-id="request-description" required>Nội dung chi tiết</BaseLabel><BaseTextarea id="request-description" v-model="createForm.description" :disabled="Boolean(createdRequest)" placeholder="Vị trí, thời điểm và tình trạng hiện tại..." :rows="5" /></div>
            <BaseFileInput :key="attachmentInputKey" id="request-attachment" accept=".jpg,.jpeg,.png,.pdf" label="Chọn ảnh hoặc PDF" hint="JPG, PNG hoặc PDF; tối đa 5 MB" @change="attachment = $event" />
            <BaseButton type="submit" block :loading="saving" :disabled="!createForm.requestTypeCode || !createForm.title.trim() || !createForm.description.trim()">{{ createdRequest ? (attachment ? 'Gửi lại tệp đính kèm' : 'Hoàn tất không đính kèm tệp') : 'Gửi yêu cầu' }}</BaseButton>
          </form>
        </BaseCard>
        <BaseCard class="!p-5 sm:!p-6"><h2 class="text-xl font-bold text-app-ink">Quy trình xử lý</h2><div class="mt-5 grid gap-3 sm:grid-cols-2"><div v-for="(step, index) in ['Gửi yêu cầu', 'Nhân viên tiếp nhận', 'Đang xử lý', 'Hoàn tất & phản hồi']" :key="step" class="rounded-app-md bg-app-bg p-4"><span class="font-mono text-xs font-bold text-app-primary">0{{ index + 1 }}</span><p class="mt-2 font-semibold text-app-ink">{{ step }}</p></div></div></BaseCard>
      </section>

      <BaseCard v-else class="mb-6 grid gap-4 !p-5 md:grid-cols-[1fr_240px_240px_auto] md:items-end">
        <BaseField id="request-keyword" v-model="filter.keyword" label="Tìm yêu cầu" placeholder="Mã, tiêu đề hoặc tài khoản" />
        <div><BaseLabel for-id="request-status-filter">Trạng thái</BaseLabel><BaseSelect id="request-status-filter" v-model="filter.status" :options="statusOptions" /></div>
        <div><BaseLabel for-id="request-priority-filter">Mức độ</BaseLabel><BaseSelect id="request-priority-filter" v-model="filter.priority" :options="priorityOptions" /></div>
        <BaseButton @click="load">Lọc danh sách</BaseButton>
      </BaseCard>

      <section>
        <div class="mb-4 flex items-center justify-between gap-3"><h2 class="text-xl font-bold text-app-ink">{{ isStudent ? 'Yêu cầu của tôi' : 'Danh sách cần xử lý' }}</h2><BaseBadge tone="info">{{ requests.length }} yêu cầu</BaseBadge></div>
        <p v-if="loading" class="rounded-app-lg border border-app-border bg-app-surface p-10 text-center text-app-muted">Đang tải dữ liệu...</p>
        <div v-else class="grid gap-4">
          <article v-for="item in requests" :key="item.id" class="grid gap-5 rounded-app-lg border border-app-border bg-app-surface p-5 lg:grid-cols-[1.2fr_0.8fr_auto] lg:items-center">
            <div><div class="flex flex-wrap items-center gap-2"><strong class="text-app-ink">{{ item.requestCode }} · {{ item.title }}</strong><BaseBadge :tone="tone(item.priority)">{{ priorityLabel(item.priority) }}</BaseBadge></div><p class="mt-1 text-sm text-app-muted">{{ item.requestTypeName }} · {{ formatDateTimeVi(item.createdAt) }}<span v-if="!isStudent"> · {{ item.studentCode || item.studentName }}</span></p><p class="mt-3 text-sm text-app-ink">{{ item.description }}</p><p v-if="item.resolutionNote" class="mt-3 rounded-app-md bg-app-bg p-3 text-sm text-app-muted"><strong class="text-app-ink">Phản hồi:</strong> {{ item.resolutionNote }}</p><div v-if="item.attachments.length" class="mt-3 flex flex-wrap gap-2"><BaseButton v-for="file in item.attachments" :key="file.id" size="sm" variant="secondary" @click="download(file)">Tải {{ file.originalName }}</BaseButton></div></div>
            <div><p class="text-xs text-app-muted">Người xử lý</p><p class="font-semibold text-app-ink">{{ item.assignedToName || 'Chưa phân công' }}</p><p v-if="item.assignedAt" class="mt-1 text-xs text-app-muted">Tiếp nhận {{ formatDateTimeVi(item.assignedAt) }}</p></div>
            <div class="flex flex-col items-stretch gap-2"><BaseBadge :tone="tone(item.status)">{{ statusLabel(item.status) }}</BaseBadge><BaseButton v-if="!isStudent && ['PENDING', 'PROCESSING'].includes(item.status)" size="sm" @click="openProcess(item)">Cập nhật xử lý</BaseButton><BaseButton v-if="!isStudent && ['RESOLVED', 'REJECTED'].includes(item.status)" size="sm" variant="secondary" @click="reopen(item)">Mở lại yêu cầu</BaseButton></div>
          </article>
          <p v-if="!requests.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">Chưa có yêu cầu phù hợp.</p>
        </div>
      </section>
    </main>

    <BaseModal :model-value="Boolean(selected)" title="Cập nhật xử lý yêu cầu" @update:model-value="selected = null">
      <form class="grid gap-4" @submit.prevent="processRequest">
        <div><BaseLabel for-id="process-status" required>Trạng thái tiếp theo</BaseLabel><BaseSelect id="process-status" v-model="processForm.status" :options="selected?.status === 'PENDING' ? [{ value: 'PROCESSING', label: 'Tiếp nhận xử lý' }, { value: 'REJECTED', label: 'Từ chối' }] : [{ value: 'RESOLVED', label: 'Đã giải quyết' }, { value: 'REJECTED', label: 'Từ chối' }]" /></div>
        <div><BaseLabel for-id="process-note" :required="processForm.status !== 'PROCESSING'">Nội dung phản hồi</BaseLabel><BaseTextarea id="process-note" v-model="processForm.resolutionNote" placeholder="Kết quả xử lý hoặc lý do từ chối" /></div>
        <BaseButton type="submit" block :loading="saving">Lưu trạng thái</BaseButton>
      </form>
    </BaseModal>
  </AppLayout>
</template>
