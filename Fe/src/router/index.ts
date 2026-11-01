import { createRouter, createWebHistory } from 'vue-router'
import { homePathForRole, parseJwt } from '@/utils/jwt'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: () => import('@/views/HomeView.vue'), meta: { public: true } },
    { path: '/home', redirect: '/' },
    { path: '/login', component: () => import('@/views/auth/LoginView.vue'), meta: { guestOnly: true } },
    { path: '/register', component: () => import('@/views/auth/RegisterView.vue'), meta: { guestOnly: true } },
    { path: '/forgot-password', component: () => import('@/views/auth/ForgotPasswordView.vue'), meta: { guestOnly: true } },
    { path: '/verify-email', component: () => import('@/views/auth/VerifyEmailView.vue'), meta: { public: true } },
    { path: '/reset-password', component: () => import('@/views/auth/ResetPasswordView.vue'), meta: { public: true } },
    { path: '/payment/vnpay-return', component: () => import('@/views/billing/VnPayReturnView.vue'), meta: { public: true } },
    { path: '/portal', component: () => import('@/views/portal/UserPortalView.vue'), meta: { requiresAuth: true, roles: ['USER'] } },
    { path: '/my-billing', component: () => import('@/views/billing/MyBillingView.vue'), meta: { requiresAuth: true, roles: ['USER'] } },
    { path: '/requests', component: () => import('@/views/operations/SupportRequestView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF', 'USER'] } },
    { path: '/operations', component: () => import('@/views/operations/DormitoryOperationsView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF', 'USER'] } },
    { path: '/notifications', component: () => import('@/views/operations/NotificationCenterView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF', 'USER'] } },
    { path: '/dashboard', component: () => import('@/views/dashboard/DashboardView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/students', component: () => import('@/views/student/StudentRegistryView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/facilities', component: () => import('@/views/facility/FacilityManagementView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/registrations', component: () => import('@/views/registration/RegistrationManagementView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/contracts', component: () => import('@/views/contract/ContractManagementView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/electricity', component: () => import('@/views/billing/ElectricityManagementView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/utilities', redirect: '/electricity' },
    { path: '/billing', component: () => import('@/views/billing/BillingManagementView.vue'), meta: { requiresAuth: true, roles: ['ADMIN', 'STAFF'] } },
    { path: '/audit-logs', component: () => import('@/views/admin/AuditLogView.vue'), meta: { requiresAuth: true, roles: ['ADMIN'] } },
  ],
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const accessToken = localStorage.getItem('ktx.accessToken')
  const role = parseJwt(accessToken)?.role
  if (to.meta.requiresAuth && !accessToken) return '/login'
  if (to.meta.guestOnly && accessToken) return homePathForRole(role)
  const roles = to.meta.roles as string[] | undefined
  if (accessToken && roles && (!role || !roles.includes(role))) return homePathForRole(role)
  // public routes (home) are always accessible
})

export default router
