<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { clearFieldFeedback, useFieldFeedback } from '@/composables/useApiFeedback'
defineOptions({ inheritAttrs: false })

const props = withDefaults(defineProps<{
  id: string
  modelValue: string | number
  type?: string
  placeholder?: string
  sampleValue?: string
  autocomplete?: string
  invalid?: boolean
  disabled?: boolean
  required?: boolean
  describedBy?: string
  defaultZero?: boolean
  restoreZeroOnBlur?: boolean
  showFeedback?: boolean
}>(), {
  type: 'text',
  placeholder: '',
  sampleValue: '',
  autocomplete: 'off',
  invalid: false,
  disabled: false,
  required: false,
  describedBy: undefined,
  defaultZero: true,
  restoreZeroOnBlur: true,
  showFeedback: true,
})

const emit = defineEmits<{
  'update:modelValue': [value: string]
  focus: [event: FocusEvent]
  blur: [event: FocusEvent]
  change: [event: Event]
}>()

const isNumber = computed(() => props.type === 'number')
const serverError = useFieldFeedback(() => props.id)
const errorId = computed(() => props.showFeedback && serverError.value ? `${props.id}-server-error` : undefined)
const descriptions = computed(() => [props.describedBy, errorId.value].filter(Boolean).join(' ') || undefined)
const effectivePlaceholder = computed(() => isNumber.value ? '' : (props.placeholder || props.sampleValue))

function updateValue(event: Event) {
  clearFieldFeedback(props.id)
  emit('update:modelValue', (event.target as HTMLInputElement).value)
}

function handleFocus(event: FocusEvent) {
  const input = event.target as HTMLInputElement
  if (isNumber.value && !props.disabled && input.value.trim() === '0') {
    input.value = ''
    emit('update:modelValue', '')
  }
  emit('focus', event)
}

function handleBlur(event: FocusEvent) {
  const input = event.target as HTMLInputElement
  if (isNumber.value && props.restoreZeroOnBlur && !props.disabled && input.value.trim() === '') {
    input.value = '0'
    emit('update:modelValue', '0')
  }
  emit('blur', event)
}

onMounted(() => {
  if (isNumber.value && props.defaultZero && String(props.modelValue ?? '').trim() === '') {
    emit('update:modelValue', '0')
  }
})
</script>

<template>
  <input
    v-bind="$attrs"
    :id="id"
    class="base-input"
    :class="{ 'base-input--invalid': invalid || Boolean(serverError) }"
    :type="type"
    :value="modelValue"
    :placeholder="effectivePlaceholder"
    :autocomplete="autocomplete"
    :aria-invalid="invalid || Boolean(serverError)"
    :aria-required="required"
    :aria-describedby="descriptions"
    :required="required"
    :disabled="disabled"
    @input="updateValue"
    @focus="handleFocus"
    @blur="handleBlur"
    @change="emit('change', $event)"
  />
  <span v-if="showFeedback && serverError" :id="errorId" class="base-field__error">{{ serverError }}</span>
</template>
