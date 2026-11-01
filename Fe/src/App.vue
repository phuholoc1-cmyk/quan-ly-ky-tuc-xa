<script setup lang="ts">
import { onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BaseToast from '@/components/base/BaseToast.vue'
import BaseErrorSummary from '@/components/base/BaseErrorSummary.vue'
import { clearApiFeedback, installFeedbackCapture } from '@/composables/useApiFeedback'
import { useTheme } from '@/composables/useTheme'
import { useAuthStore } from '@/stores/auth'

const { initTheme } = useTheme()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
let removeCapture: (() => void) | undefined
watch(() => route.fullPath, () => clearApiFeedback())
onBeforeUnmount(() => removeCapture?.())

onMounted(async () => {
  removeCapture = installFeedbackCapture()
  initTheme()
  await router.isReady()
  if (auth.isAuthenticated) auth.loadSession().catch(() => undefined)
})
</script>

<template>
  <div class="app-root">
    <div class="ambient-glow ambient-glow--1" aria-hidden="true" />
    <div class="ambient-glow ambient-glow--2" aria-hidden="true" />
    <RouterView />
    <BaseErrorSummary floating />
    <BaseToast />
  </div>
</template>
