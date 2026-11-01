<script setup lang="ts">
withDefaults(defineProps<{
  columns: Array<{ key: string; label: string }>
  rows: Array<Record<string, unknown>>
  formatter?: (value: unknown, key: string) => string
  emptyText?: string
  caption?: string
}>(), {
  formatter: (value: unknown) => String(value ?? '—'),
  emptyText: 'Không có dữ liệu.',
  caption: 'Bảng dữ liệu',
})
</script>

<template>
  <div class="overflow-x-auto">
    <table class="w-full min-w-[850px] border-collapse text-left text-sm">
      <caption class="sr-only">{{ caption }}</caption>
      <thead class="bg-app-bg"><tr><th v-for="column in columns" :key="column.key" scope="col" class="whitespace-nowrap border-b border-app-border px-4 py-3 font-bold text-app-muted">{{ column.label }}</th></tr></thead>
      <tbody><tr v-for="(row, index) in rows" :key="index" class="border-b border-app-border last:border-0"><td v-for="column in columns" :key="column.key" class="max-w-[320px] px-4 py-3 text-app-ink"><span class="line-clamp-2">{{ formatter(row[column.key], column.key) }}</span></td></tr></tbody>
    </table>
    <p v-if="!rows.length" class="p-10 text-center text-app-muted">{{ emptyText }}</p>
  </div>
</template>
