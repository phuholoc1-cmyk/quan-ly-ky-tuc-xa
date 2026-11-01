<script setup lang="ts">
import { clearFieldFeedback, useFieldFeedback } from '@/composables/useApiFeedback'
defineOptions({ inheritAttrs: false })
const props = withDefaults(defineProps<{
  id: string
  modelValue: string
  placeholder?: string
  rows?: number
  invalid?: boolean
}>(), { placeholder: '', rows: 4, invalid: false })

const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const serverError = useFieldFeedback(() => props.id)
</script>

<template>
  <textarea
    v-bind="$attrs"
    :id="id"
    class="base-input min-h-24 resize-y"
    :class="{ 'base-input--invalid': invalid || Boolean(serverError) }"
    :value="modelValue"
    :placeholder="placeholder"
    :rows="rows"
    :aria-invalid="invalid || Boolean(serverError)"
    :aria-describedby="serverError ? `${id}-server-error` : undefined"
    @input="clearFieldFeedback(id); emit('update:modelValue', ($event.target as HTMLTextAreaElement).value)"
  />
  <span v-if="serverError" :id="`${id}-server-error`" class="base-field__error">{{ serverError }}</span>
</template>
