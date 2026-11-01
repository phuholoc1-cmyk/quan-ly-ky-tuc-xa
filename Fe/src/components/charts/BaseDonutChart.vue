<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    items: Array<{ label: string; value: number; color?: string }>
    size?: number
    strokeWidth?: number
    centerLabel?: string
    centerValue?: string
  }>(),
  {
    size: 160,
    strokeWidth: 20,
    centerLabel: '',
    centerValue: '',
  },
)

const palette = [
  '#0d9488', // Teal
  '#3b82f6', // Blue
  '#f59e0b', // Amber
  '#ec4899', // Pink
  '#8b5cf6', // Purple
  '#10b981', // Emerald
  '#ef4444', // Red
]

const total = computed(() => {
  return props.items.reduce((sum, item) => sum + item.value, 0)
})

const segments = computed(() => {
  if (total.value <= 0) return []
  const radius = (props.size - props.strokeWidth) / 2
  const circumference = 2 * Math.PI * radius
  let accumulatedAngle = -90 // Bắt đầu từ 12 giờ

  return props.items.map((item, index) => {
    const fraction = item.value / total.value
    const strokeDasharray = `${fraction * circumference} ${circumference}`
    const rotation = accumulatedAngle
    accumulatedAngle += fraction * 360

    return {
      label: item.label,
      value: item.value,
      percentage: Math.round(fraction * 100),
      color: item.color || palette[index % palette.length],
      strokeDasharray,
      rotation,
    }
  })
})

const radius = computed(() => (props.size - props.strokeWidth) / 2)
const center = computed(() => props.size / 2)
</script>

<template>
  <div class="flex flex-col items-center gap-4 sm:flex-row sm:justify-around">
    <!-- SVG Circle Chart -->
    <div class="relative flex items-center justify-center shrink-0" :style="{ width: `${size}px`, height: `${size}px` }">
      <svg :width="size" :height="size" class="transform -rotate-90">
        <!-- Vòng nền xám nhạt -->
        <circle
          :cx="center"
          :cy="center"
          :r="radius"
          fill="transparent"
          stroke="currentColor"
          class="text-app-bg dark:text-app-border/40"
          :stroke-width="strokeWidth"
        />
        <!-- Các cung tròn dữ liệu -->
        <circle
          v-for="(seg, idx) in segments"
          :key="idx"
          :cx="center"
          :cy="center"
          :r="radius"
          fill="transparent"
          :stroke="seg.color"
          :stroke-width="strokeWidth"
          :stroke-dasharray="seg.strokeDasharray"
          :transform="`rotate(${seg.rotation} ${center} ${center})`"
          stroke-linecap="round"
          class="transition-all duration-700 ease-out"
        />
      </svg>

      <!-- Nội dung giữa tâm Donut -->
      <div v-if="centerValue || centerLabel" class="absolute inset-0 flex flex-col items-center justify-center text-center pointer-events-none px-2">
        <span v-if="centerValue" class="font-display text-lg font-black text-app-ink leading-tight">
          {{ centerValue }}
        </span>
        <span v-if="centerLabel" class="text-[11px] font-semibold text-app-muted leading-tight">
          {{ centerLabel }}
        </span>
      </div>
    </div>

    <!-- Chú giải Legend -->
    <div class="flex flex-col gap-2 min-w-44">
      <div
        v-for="(seg, idx) in segments"
        :key="idx"
        class="flex items-center justify-between gap-3 text-xs"
      >
        <span class="flex items-center gap-2 truncate text-app-ink font-medium" :title="seg.label">
          <span class="h-2.5 w-2.5 shrink-0 rounded-full" :style="{ backgroundColor: seg.color }" />
          <span class="truncate">{{ seg.label }}</span>
        </span>
        <span class="shrink-0 font-mono font-bold text-app-muted">
          {{ seg.value }} ({{ seg.percentage }}%)
        </span>
      </div>

      <div v-if="!items.length || total === 0" class="text-xs text-app-muted text-center py-2">
        Chưa có dữ liệu phân bố.
      </div>
    </div>
  </div>
</template>
