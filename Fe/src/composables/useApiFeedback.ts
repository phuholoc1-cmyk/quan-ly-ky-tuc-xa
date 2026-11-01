import { computed, nextTick, ref } from 'vue'
import { describeApiError, fieldLabels, type UserFacingError } from '@/utils/apiError'

export interface RequestFeedbackContext {
  path: string
  scopeId: string
  ids: string[]
  revisions: Record<string, number>
  sequence: number
  interactive: boolean
}

interface Feedback extends UserFacingError {
  scopeId: string
  targets: Array<{ id: string; label: string; message: string }>
  sequence: number
}

const feedback = ref<Feedback | null>(null)
const revisions = new Map<string, number>()
const latestRequests = new Map<string, number>()
let sequence = 0
let lastInteraction: { element: Element; at: number } | null = null

// Explicit aliases connect the existing screen IDs to API fields. Never guess by
// user-entered values: those can be duplicated or contain sensitive information.
const aliases: Record<string, string[]> = {
  studentCode: ['register-student-code'], fullName: ['register-full-name'],
  email: ['email', 'register-email', 'forgot-email'], password: ['password', 'register-password', 'reset-password'],
  confirmPassword: ['register-confirm-password', 'reset-confirm'], phone: ['register-phone'],
  newPassword: ['reset-password'],
  code: ['bld-code'], name: ['bld-name', 'floor-name', 'policy-name'], address: ['bld-address'],
  description: ['bld-desc', 'rm-desc', 'policy-description', 'request-description', 'violation-description'],
  totalFloors: ['bld-floors'], floorNumber: ['floor-number'], roomNumber: ['rm-no'],
  capacity: ['rm-cap'], areaSqm: ['rm-area'], roomType: ['rm-type', 'policy-room-type', 'portal-room-type'],
  requestedRoomType: ['portal-room-type'], genderType: ['bld-gender', 'portal-gender'], requestedGenderType: ['portal-gender'],
  roomId: ['assignment-room', 'target-room', 'transfer-room', 'meter-room', 'meter-room-select'],
  requestedRoomId: ['transfer-room'], bedId: ['assignment-bed', 'target-bed'], targetBedId: ['target-bed'],
  pricePolicyId: ['rm-price-policy'], assignmentId: ['contract-assignment'],
  contractId: ['invoice-contract'], invoiceId: ['payment-invoice', 'violation-invoice'], userId: ['violation-user'],
  meterCode: ['meter-code', 'meter-code-input'], meterId: ['reading-meter'],
  utilityType: ['meter-type', 'meter-type-select', 'tariff-type'], unit: ['meter-unit', 'meter-unit-input'],
  currentValue: ['reading-current', 'reading-current-val', 'batch-input-*'],
  unitPrice: ['tariff-price', 'tariff-price-input'], pricePerMonth: ['policy-price'],
  amount: ['payment-amount'], deposit: ['contract-deposit'],
  serviceFee: ['invoice-service'], discount: ['invoice-discount'], fineAmount: ['invoice-fine', 'violation-fine'],
  additionalCharge: ['additional-charge'], chargeInvoiceId: ['return-invoice'],
  billingPeriod: ['reading-period', 'invoice-period', 'select-month-input'], dueDate: ['invoice-due'],
  startDate: ['assignment-start', 'contract-start'], endDate: ['assignment-end', 'contract-end'],
  newEndDate: ['contract-new-end'], preferredStartDate: ['portal-start'], preferredEndDate: ['portal-end'],
  effectiveFrom: ['policy-from', 'tariff-from', 'tariff-from-date'], effectiveTo: ['policy-to', 'tariff-to', 'tariff-to-date'],
  from: ['audit-from', 'filter-from-date', 'my-payment-from'], to: ['audit-to', 'filter-to-date', 'my-payment-to'],
  requestedReturnDate: ['return-date'], occurredAt: ['violation-time'], title: ['request-title'],
  reason: ['transfer-reason', 'return-reason', 'contract-termination', 'violation-note'],
  rejectionReason: ['rejection-reason'], reviewNote: ['transfer-note', 'return-note'],
  inspectionNote: ['inspection-note'], resolutionNote: ['process-note', 'violation-note'],
  status: ['process-status', 'meter-status', 'meter-status-select'], decision: ['return-decision', 'transfer-decision'],
  requestTypeCode: ['request-type'], priority: ['request-priority'],
  evidenceUrl: ['violation-evidence'], violationType: ['violation-type'],
  file: ['student-registry-file', 'request-attachment', 'rm-image-file'], image: ['rm-image-file'],
}

export function fieldKeysForId(id: string): string[] {
  return Object.entries(aliases).filter(([, ids]) => ids.some((value) =>
    value.endsWith('*') ? id.startsWith(value.slice(0, -1)) : id === value)).map(([key]) => key)
}

function visible(element: Element): boolean {
  return element instanceof HTMLElement && element.getClientRects().length > 0
}

function currentScope(element?: Element | null) {
  return element?.closest<HTMLElement>('[data-feedback-scope]') || null
}

export function captureFeedbackContext(interactive: boolean): RequestFeedbackContext {
  const recent = lastInteraction && Date.now() - lastInteraction.at < 2000 && lastInteraction.element.isConnected
    ? lastInteraction.element : null
  const scope = currentScope(interactive ? (recent || document.activeElement) : document.activeElement)
  const root = scope || (interactive && recent?.closest('form')) || document.querySelector('main') || document.body
  const ids = Array.from(root.querySelectorAll<HTMLElement>('input[id], select[id], textarea[id]'))
    .filter((input) => visible(input) && !input.hasAttribute('disabled')).map((input) => input.id)
  const context = {
    path: window.location.pathname, scopeId: scope?.dataset.feedbackScope || '', ids,
    revisions: Object.fromEntries(ids.map((id) => [id, revisions.get(id) || 0])),
    sequence: ++sequence, interactive,
  }
  if (interactive && feedback.value?.scopeId === context.scopeId) feedback.value = null
  if (interactive) latestRequests.set(context.scopeId, context.sequence)
  return context
}

export function resolveApiFeedback(context: RequestFeedbackContext) {
  if (feedback.value?.scopeId === context.scopeId && feedback.value.sequence <= context.sequence) feedback.value = null
}

export function clearApiFeedback(scopeId?: string) {
  if (scopeId === undefined || feedback.value?.scopeId === scopeId) feedback.value = null
}

export function clearFieldFeedback(id: string) {
  revisions.set(id, (revisions.get(id) || 0) + 1)
  if (feedback.value?.targets.some((target) => target.id === id)) {
    feedback.value.targets = feedback.value.targets.filter((target) => target.id !== id)
    if (!feedback.value.targets.length) feedback.value = null
  }
}

export function useFieldFeedback(id: () => string) {
  return computed(() => feedback.value?.targets.find((target) => target.id === id())?.message || '')
}

export async function publishApiFeedback(cause: unknown, context?: RequestFeedbackContext) {
  if (!context || context.path !== window.location.pathname) return
  if (context.interactive && (latestRequests.get(context.scopeId) || 0) > context.sequence) return
  // A late response from a closed dialog must not mark a different form.
  if (context.scopeId && !document.querySelector(`[data-feedback-scope="${context.scopeId}"]`)) return
  if (feedback.value && feedback.value.sequence > context.sequence) return
  const description = describeApiError(cause)
  const targets: Feedback['targets'] = []
  for (const id of context.ids) {
    if ((revisions.get(id) || 0) !== context.revisions[id]) continue
    const element = document.getElementById(id)
    if (!element || !visible(element)) continue
    const field = fieldKeysForId(id).find((key) => description.fields[key])
    if (!field) continue
    const label = Array.from(document.querySelectorAll('label')).find((item) => item.htmlFor === id)
      ?.textContent?.replace(/\*/g, '').trim() || fieldLabels[field]
    targets.push({ id, label, message: description.fields[field] })
  }
  feedback.value = { ...description, scopeId: context.scopeId, targets, sequence: context.sequence }
  await nextTick()
  const editedWhilePending = context.ids.some((id) => (revisions.get(id) || 0) !== context.revisions[id])
  if (context.interactive && targets.length && !editedWhilePending) focusFeedbackField(targets[0].id)
}

export function focusFeedbackField(id: string) {
  const input = document.getElementById(id)
  const visibleTarget = input instanceof HTMLInputElement && input.type === 'file' ? input.closest('.base-file-input') : input
  visibleTarget?.scrollIntoView({ block: 'center', behavior: 'auto' })
  input?.focus({ preventScroll: true })
}

export async function showFormFeedback(message: string, fields: Record<string, string>) {
  const context = captureFeedbackContext(true)
  const targets = context.ids.filter((id) => fieldKeysForId(id).some((key) => fields[key])).map((id) => {
    const field = fieldKeysForId(id).find((key) => fields[key])!
    return { id, label: fieldLabels[field] || 'Thông tin cần kiểm tra', message: fields[field] }
  })
  feedback.value = { title: 'Cần kiểm tra lại thông tin', message, fields, kind: 'input', targets, scopeId: context.scopeId, sequence: context.sequence }
  await nextTick()
  if (targets.length) focusFeedbackField(targets[0].id)
}

export function installFeedbackCapture() {
  const record = (event: Event) => {
    if (event.target instanceof Element) lastInteraction = { element: event.target, at: Date.now() }
  }
  document.addEventListener('click', record, true)
  document.addEventListener('submit', record, true)
  return () => {
    document.removeEventListener('click', record, true)
    document.removeEventListener('submit', record, true)
  }
}

export function useApiFeedback() { return { feedback, clearApiFeedback, focusFeedbackField } }
