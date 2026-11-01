<script setup lang="ts">
import { ref, computed } from 'vue'
import BaseInput from './BaseInput.vue'
import BaseLabel from './BaseLabel.vue'
import { useFieldFeedback } from '@/composables/useApiFeedback'

const props = withDefaults(defineProps<{
  id: string
  label: string
  modelValue: string
  type?: string
  placeholder?: string
  sampleValue?: string
  autocomplete?: string
  error?: string
  required?: boolean
  showToggle?: boolean
  disabled?: boolean
  defaultZero?: boolean
  restoreZeroOnBlur?: boolean
}>(), {
  type: 'text',
  placeholder: '',
  sampleValue: '',
  autocomplete: 'off',
  error: '',
  required: false,
  showToggle: false,
  disabled: false,
  defaultZero: true,
  restoreZeroOnBlur: true,
})

const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

const passwordVisible = ref(false)
const serverError = useFieldFeedback(() => props.id)
const effectiveError = computed(() => props.error || serverError.value)

const effectiveType = computed(() => {
  if (props.type === 'password' && props.showToggle) {
    return passwordVisible.value ? 'text' : 'password'
  }
  return props.type
})

const describedBy = computed(() => {
  const ids = []
  if (props.type === 'number' && props.defaultZero) ids.push(`${props.id}-number-hint`)
  if (effectiveError.value) ids.push(`${props.id}-error`)
  return ids.length ? ids.join(' ') : undefined
})
</script>

<template>
  <div class="base-field">
    <BaseLabel :for-id="id" :required="required">{{ label }}</BaseLabel>
    <div class="base-field__input-wrap">
      <BaseInput
        :id="id"
        :model-value="modelValue"
        :type="effectiveType"
        :placeholder="placeholder"
        :sample-value="sampleValue"
        :autocomplete="autocomplete"
        :invalid="Boolean(effectiveError)"
        :show-feedback="false"
        :disabled="disabled"
        :required="required"
        :described-by="describedBy"
        :default-zero="defaultZero"
        :restore-zero-on-blur="restoreZeroOnBlur"
        :style="showToggle && type === 'password' ? 'padding-right: 3rem' : ''"
        @update:model-value="emit('update:modelValue', $event)"
      />
      <button
        v-if="showToggle && type === 'password'"
        type="button"
        class="base-field__eye-btn"
        :title="passwordVisible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'"
        :aria-label="passwordVisible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'"
        @click="passwordVisible = !passwordVisible"
      >
        <!-- Eye open -->
        <svg v-if="!passwordVisible" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
          <circle cx="12" cy="12" r="3" />
        </svg>
        <!-- Eye closed -->
        <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24" />
          <line x1="1" y1="1" x2="23" y2="23" />
        </svg>
      </button>
    </div>
    <span v-if="type === 'number' && defaultZero" :id="`${id}-number-hint`" class="sr-only">
      Giá trị mặc định là 0 và sẽ được xóa khi ô nhận tiêu điểm.
    </span>
    <span v-if="effectiveError" :id="`${id}-error`" class="base-field__error">{{ effectiveError }}</span>
  </div>
</template>
