<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import AppLayout from '@/layouts/AppLayout.vue'
import BaseBadge from '@/components/base/BaseBadge.vue'
import BaseButton from '@/components/base/BaseButton.vue'
import { useToast } from '@/composables/useToast'
import { apiErrorMessage } from '@/utils/apiError'
import { formatDateTimeVi } from '@/utils/display'
import { operationsService, type Notification } from '@/services/operationsService'

const toast = useToast()
const loading = ref(true)
const notifications = ref<Notification[]>([])
const unread = computed(() => notifications.value.filter((item) => !item.read).length)

async function load() {
  loading.value = true
  try { notifications.value = await operationsService.notifications() }
  catch (cause) { toast.error(apiErrorMessage(cause, 'Không tải được thông báo.')) }
  finally { loading.value = false }
}
async function markRead(item: Notification) {
  if (item.read) return
  try { await operationsService.markNotificationRead(item.id); item.read = true; item.readAt = new Date().toISOString() }
  catch (cause) { toast.error(apiErrorMessage(cause)) }
}
async function markAll() {
  try { await operationsService.markAllNotificationsRead(); notifications.value.forEach((item) => { item.read = true }); toast.success('Đã đánh dấu tất cả thông báo là đã đọc.') }
  catch (cause) { toast.error(apiErrorMessage(cause)) }
}
onMounted(load)
</script>

<template>
  <AppLayout>
    <main class="mx-auto w-full max-w-[1100px] p-5 sm:p-7 lg:p-10">
      <header class="mb-7 flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div><p class="font-mono text-xs font-bold uppercase tracking-[0.2em] text-app-primary">Trung tâm thông báo</p><h1 class="mt-2 font-display text-3xl font-extrabold tracking-tight text-app-ink sm:text-5xl">Thông báo của bạn</h1><p class="mt-2 text-app-muted">Các cập nhật về hồ sơ, vận hành và tài chính được lưu tại đây.</p></div>
        <BaseButton variant="secondary" :disabled="unread === 0" @click="markAll">Đánh dấu tất cả đã đọc</BaseButton>
      </header>
      <div class="mb-4 flex items-center justify-between"><h2 class="text-xl font-bold text-app-ink">Mới nhất</h2><BaseBadge tone="info">{{ unread }} chưa đọc</BaseBadge></div>
      <p v-if="loading" class="rounded-app-lg border border-app-border bg-app-surface p-10 text-center text-app-muted">Đang tải thông báo...</p>
      <section v-else class="grid gap-3">
        <article v-for="item in notifications" :key="item.id" class="grid gap-4 rounded-app-lg border p-5 sm:grid-cols-[1fr_auto] sm:items-center" :class="item.read ? 'border-app-border bg-app-surface' : 'border-app-primary/40 bg-app-primary/5'">
          <div><div class="flex flex-wrap items-center gap-2"><strong class="text-app-ink">{{ item.title }}</strong><BaseBadge v-if="!item.read" tone="info">Mới</BaseBadge></div><p class="mt-2 text-sm text-app-ink">{{ item.content }}</p><p class="mt-2 text-xs text-app-muted">{{ formatDateTimeVi(item.createdAt) }}</p></div>
          <BaseButton v-if="!item.read" size="sm" variant="secondary" @click="markRead(item)">Đánh dấu đã đọc</BaseButton>
        </article>
        <p v-if="!notifications.length" class="rounded-app-lg border border-dashed border-app-border p-10 text-center text-app-muted">Bạn chưa có thông báo nào.</p>
      </section>
    </main>
  </AppLayout>
</template>
