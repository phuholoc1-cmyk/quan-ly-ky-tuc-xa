<script setup lang="ts">
import { computed } from 'vue'
const props = withDefaults(defineProps<{ items: Array<{ label: string; value: number; secondaryValue?: number }>; valueLabel?: string; secondaryLabel?: string; formatter?: (value: number) => string }>(), { valueLabel: 'Giá trị', secondaryLabel: '', formatter: (value: number) => String(value) })
const maximum = computed(() => Math.max(1, ...props.items.flatMap((item) => [item.value, item.secondaryValue || 0])))
function width(value: number) { return `${Math.max(value > 0 ? 2 : 0, value / maximum.value * 100)}%` }
</script>
<template>
  <div class="grid gap-4" role="img" :aria-label="secondaryLabel ? `${valueLabel} và ${secondaryLabel}` : valueLabel">
    <div v-if="secondaryLabel" class="flex flex-wrap gap-4 text-xs text-app-muted"><span class="flex items-center gap-2"><i class="h-2.5 w-2.5 rounded-full bg-app-primary" />{{ valueLabel }}</span><span class="flex items-center gap-2"><i class="h-2.5 w-2.5 rounded-full bg-blue-400" />{{ secondaryLabel }}</span></div>
    <div v-for="item in items" :key="item.label" class="grid gap-2 sm:grid-cols-[120px_1fr_auto] sm:items-center"><span class="truncate text-sm font-semibold text-app-ink" :title="item.label">{{ item.label }}</span><div class="grid gap-1.5"><div class="h-2.5 overflow-hidden rounded-full bg-app-bg"><div class="h-full rounded-full bg-app-primary transition-[width] duration-500" :style="{ width: width(item.value) }" /></div><div v-if="item.secondaryValue !== undefined" class="h-2.5 overflow-hidden rounded-full bg-app-bg"><div class="h-full rounded-full bg-blue-400 transition-[width] duration-500" :style="{ width: width(item.secondaryValue) }" /></div></div><span class="whitespace-nowrap text-right text-xs font-bold text-app-muted">{{ formatter(item.value) }}</span></div>
    <p v-if="!items.length" class="py-8 text-center text-sm text-app-muted">Chưa có dữ liệu trong khoảng thời gian này.</p>
  </div>
</template>
