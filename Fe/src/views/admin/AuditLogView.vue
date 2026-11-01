<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import BaseCard from '@/components/base/BaseCard.vue'
import BaseDataTable from '@/components/base/BaseDataTable.vue'
import BaseField from '@/components/base/BaseField.vue'
import BaseLabel from '@/components/base/BaseLabel.vue'
import BaseSelect from '@/components/base/BaseSelect.vue'
import { useToast } from '@/composables/useToast'
import { useGsap } from '@/composables/useGsap'
import { auditLogService, type AuditLogPage } from '@/services/auditLogService'
import { apiErrorMessage } from '@/utils/apiError'
import { enumLabel, formatDateTimeVi } from '@/utils/display'

const toast = useToast()
const { reveal } = useGsap()
const content = ref<HTMLElement | null>(null)
const loading = ref(false)
const exporting = ref(false)
const actions = ref<string[]>([])
const page = ref<AuditLogPage | null>(null)

const now = new Date()
const thirtyDaysAgo = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 29)
const filters = reactive({
  keyword: '',
  action: '',
  from: thirtyDaysAgo.toISOString().slice(0, 10),
  to: now.toISOString().slice(0, 10),
})

const columns = [
  { key: 'createdAt', label: 'Thời gian' },
  { key: 'actor', label: 'Người thực hiện' },
  { key: 'action', label: 'Hành động' },
  { key: 'entity', label: 'Đối tượng' },
  { key: 'ipAddress', label: 'Địa chỉ IP' },
  { key: 'userAgent', label: 'Thiết bị / trình duyệt' },
]

const actionOptions = computed(() => [
  { value: '', label: 'Tất cả hành động' },
  ...actions.value.map((action) => ({ value: action, label: enumLabel(action) })),
])

const rows = computed(() => (page.value?.content || []).map((item) => ({
  ...item,
  actor: item.email ? `${item.username} · ${item.email}` : item.username,
  entity: item.entityType ? `${enumLabel(item.entityType)}${item.entityId ? ` · ${item.entityId}` : ''}` : '—',
})))

function requestParams(targetPage = 0) {
  return {
    keyword: filters.keyword.trim() || undefined,
    action: filters.action || undefined,
    from: filters.from || undefined,
    to: filters.to || undefined,
    page: targetPage,
    size: 20,
    sort: 'createdAt,desc',
  }
}

function displayCell(value: unknown, key: string) {
  if (value === null || value === undefined || value === '') return '—'
  if (key === 'createdAt') return formatDateTimeVi(String(value))
  if (key === 'action') return enumLabel(String(value))
  return String(value)
}

async function load(targetPage = 0) {
  if (filters.from && filters.to && filters.from > filters.to) {
    toast.warning('Ngày bắt đầu không được sau ngày kết thúc.')
    return
  }
  loading.value = true
  try {
    page.value = await auditLogService.search(requestParams(targetPage))
    await nextTick()
    if (content.value) reveal(content.value.querySelectorAll('[data-reveal]'))
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không tải được nhật ký hệ thống.'))
  } finally {
    loading.value = false
  }
}

async function exportCsv() {
  exporting.value = true
  try {
    const { page: ignoredPage, size: ignoredSize, sort: ignoredSort, ...params } = requestParams()
    void ignoredPage; void ignoredSize; void ignoredSort
    await auditLogService.exportCsv(params)
    toast.success('Đã tải nhật ký hệ thống.')
  } catch (cause) {
    toast.error(apiErrorMessage(cause, 'Không thể xuất nhật ký hệ thống.'))
  } finally {
    exporting.value = false
  }
}

function resetFilters() {
  filters.keyword = ''
  filters.action = ''
  filters.from = thirtyDaysAgo.toISOString().slice(0, 10)
  filters.to = now.toISOString().slice(0, 10)
  load(0)
}

onMounted(async () => {
  try { actions.value = await auditLogService.actions() } catch { actions.value = [] }
  await load()
})
</script>

<template>
  <AppLayout>
    <main ref="content" class="mx-auto w-full max-w-[1500px] p-5 sm:p-7 lg:p-10">
      <header data-reveal class="mb-7 flex flex-col justify-between gap-4 lg:flex-row lg:items-end">
        <div>
          <p class="font-mono text-xs font-bold uppercase tracking-[0.2em] text-app-primary">Quản trị hệ thống</p>
          <h1 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-app-ink sm:text-5xl">Nhật ký hệ thống</h1>
          <p class="mt-2 max-w-3xl text-app-muted">Theo dõi người thực hiện, hành động, thời gian và nguồn truy cập của các nghiệp vụ quan trọng.</p>
        </div>
        <BaseBadge tone="success">Chỉ quản trị viên</BaseBadge>
      </header>

      <BaseCard data-reveal class="mb-6 !p-5">
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-[1.4fr_1fr_0.8fr_0.8fr] xl:items-end">
          <BaseField id="audit-keyword" v-model="filters.keyword" label="Tìm kiếm" placeholder="Tài khoản, email, hành động hoặc đối tượng" />
          <div>
            <BaseLabel for-id="audit-action">Hành động</BaseLabel>
            <BaseSelect id="audit-action" v-model="filters.action" :options="actionOptions" />
          </div>
          <BaseField id="audit-from" v-model="filters.from" type="date" label="Từ ngày" />
          <BaseField id="audit-to" v-model="filters.to" type="date" label="Đến ngày" />
        </div>
        <div class="mt-4 flex flex-wrap justify-end gap-3">
          <BaseButton variant="tertiary" :disabled="loading" @click="resetFilters">Đặt lại</BaseButton>
          <BaseButton variant="secondary" :loading="exporting" @click="exportCsv">Xuất CSV</BaseButton>
          <BaseButton :loading="loading" @click="load(0)">Lọc nhật ký</BaseButton>
        </div>
      </BaseCard>

      <BaseCard data-reveal class="overflow-hidden !p-0">
        <div class="flex flex-col gap-2 border-b border-app-border px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 class="font-display text-lg font-bold text-app-ink">Lịch sử thao tác</h2>
            <p class="text-sm text-app-muted">Dữ liệu chỉ đọc và không cho phép chỉnh sửa hoặc xóa.</p>
          </div>
          <BaseBadge>{{ page?.totalElements || 0 }} bản ghi</BaseBadge>
        </div>
        <p v-if="loading && !page" class="p-12 text-center text-app-muted">Đang tải nhật ký hệ thống...</p>
        <BaseDataTable v-else caption="Nhật ký thao tác hệ thống" :columns="columns" :rows="rows" :formatter="displayCell" empty-text="Không có nhật ký phù hợp bộ lọc." />
        <div v-if="page && page.totalPages > 1" class="flex flex-col gap-3 border-t border-app-border px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
          <p class="text-sm text-app-muted">Trang {{ page.number + 1 }} / {{ page.totalPages }}</p>
          <div class="flex gap-3">
            <BaseButton size="sm" variant="secondary" :disabled="page.first || loading" @click="load(page.number - 1)">Trang trước</BaseButton>
            <BaseButton size="sm" variant="secondary" :disabled="page.last || loading" @click="load(page.number + 1)">Trang sau</BaseButton>
          </div>
        </div>
      </BaseCard>
    </main>
  </AppLayout>
</template>
