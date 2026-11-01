<script setup lang="ts">
import { computed } from 'vue'
import BaseButton from './BaseButton.vue'
import { useApiFeedback } from '@/composables/useApiFeedback'

const props = withDefaults(defineProps<{ scopeId?: string; floating?: boolean }>(), { scopeId: '', floating: false })
const { feedback, clearApiFeedback, focusFeedbackField } = useApiFeedback()
const current = computed(() => feedback.value?.scopeId === props.scopeId ? feedback.value : null)
</script>

<template>
  <section v-if="current" class="api-error-summary" :class="{ 'api-error-summary--floating': floating }" role="alert" aria-atomic="true">
    <div class="flex items-start justify-between gap-3">
      <div class="min-w-0">
        <h2 class="font-bold">{{ current.title }}</h2>
        <p class="mt-1 text-sm leading-6">{{ current.message }}</p>
      </div>
      <BaseButton variant="ghost" size="sm" aria-label="Đóng thông báo lỗi" @click="clearApiFeedback(scopeId)">Đóng</BaseButton>
    </div>
    <div v-if="current.targets.length" class="mt-3">
      <p class="text-sm font-semibold">Các mục cần kiểm tra:</p>
      <div class="mt-2 flex flex-wrap gap-2">
        <BaseButton v-for="target in current.targets" :key="target.id" variant="secondary" size="sm" @click="focusFeedbackField(target.id)">{{ target.label }}</BaseButton>
      </div>
    </div>
  </section>
</template>
