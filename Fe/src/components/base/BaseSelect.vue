<script setup lang="ts">
import { clearFieldFeedback, useFieldFeedback } from '@/composables/useApiFeedback'
const props = withDefaults(
  defineProps<{
    id: string
    modelValue: string
    options: Array<{ label: string; value: string }>
    disabled?: boolean
  }>(),
  {
    disabled: false,
  },
)
const serverError = useFieldFeedback(() => props.id)

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()
</script>

<template>
  <div class="base-select-wrapper">
    <select
      :id="id"
      class="base-select"
      :class="{ 'base-input--invalid': Boolean(serverError) }"
      :value="modelValue"
      :disabled="disabled"
      :aria-invalid="Boolean(serverError)"
      :aria-describedby="serverError ? `${id}-server-error` : undefined"
      @change="clearFieldFeedback(id); emit('update:modelValue', ($event.target as HTMLSelectElement).value)"
    >
      <option v-for="opt in options" :key="opt.value" :value="opt.value">
        {{ opt.label }}
      </option>
    </select>
    <div class="base-select__arrow" :class="{ 'base-select__arrow--error': Boolean(serverError) }" aria-hidden="true">
      <svg viewBox="0 0 20 20" fill="currentColor" width="16" height="16">
        <path fill-rule="evenodd" d="M5.293 7.293a1 1 0 011.414 0L10 10.586l3.293-3.293a1 1 0 111.414 1.414l-4 4a1 1 0 01-1.414 0l-4-4a1 1 0 010-1.414z" clip-rule="evenodd" />
      </svg>
    </div>
    <span v-if="serverError" :id="`${id}-server-error`" class="base-field__error">{{ serverError }}</span>
  </div>
</template>
