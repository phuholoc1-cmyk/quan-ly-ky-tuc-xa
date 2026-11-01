<script setup lang="ts">
import { onBeforeUnmount, useId } from 'vue'
import BaseErrorSummary from './BaseErrorSummary.vue'
import { clearApiFeedback } from '@/composables/useApiFeedback'
const scopeId = `form-${useId()}`
onBeforeUnmount(() => clearApiFeedback(scopeId))
defineProps<{ labelledBy?: string }>()
defineEmits<{ submit: [] }>()
</script>

<template>
  <form class="base-form" :data-feedback-scope="scopeId" :aria-labelledby="labelledBy" @submit.prevent="$emit('submit')">
    <BaseErrorSummary :scope-id="scopeId" />
    <slot />
  </form>
</template>
