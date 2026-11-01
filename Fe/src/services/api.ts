import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { captureFeedbackContext, resolveApiFeedback, publishApiFeedback, type RequestFeedbackContext } from '@/composables/useApiFeedback'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'
export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: { 'Content-Type': 'application/json' },
})
const authApi = axios.create({ baseURL: API_BASE_URL, headers: { 'Content-Type': 'application/json' } })
type RetriableRequest = InternalAxiosRequestConfig & { _retry?: boolean; _feedback?: RequestFeedbackContext }
type RefreshResponse = { data: { accessToken: string; refreshToken: string } }
let refreshPromise: Promise<string> | null = null

function clearStoredSession() {
  localStorage.removeItem('ktx.accessToken')
  localStorage.removeItem('ktx.refreshToken')
  localStorage.removeItem('ktx.userFullName')
  localStorage.removeItem('ktx.userProfile')
}

function redirectToLogin() {
  clearStoredSession()
  if (!window.location.pathname.startsWith('/login')) {
    window.location.assign('/login?sessionExpired=1')
  }
}

async function refreshAccessToken() {
  const refreshToken = localStorage.getItem('ktx.refreshToken')
  if (!refreshToken) throw new Error('Missing refresh token')
  const { data } = await authApi.post<RefreshResponse>('/auth/refresh', null, { params: { refreshToken } })
  localStorage.setItem('ktx.accessToken', data.data.accessToken)
  localStorage.setItem('ktx.refreshToken', data.data.refreshToken)
  return data.data.accessToken
}

api.interceptors.request.use((config) => {
  const request = config as RetriableRequest
  request._feedback ??= captureFeedbackContext(!['get', 'head', 'options'].includes(config.method || 'get'))
  const token = localStorage.getItem('ktx.accessToken')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

api.interceptors.response.use(
  (response) => {
    const context = (response.config as RetriableRequest)._feedback
    if (context?.interactive) resolveApiFeedback(context)
    return response
  },
  async (error: AxiosError) => {
    const status = error.response?.status
    const request = error.config as RetriableRequest | undefined
    const isAuthRequest = request?.url?.includes('/auth/')

    if (status === 401 && request && !request._retry && !isAuthRequest && localStorage.getItem('ktx.accessToken')) {
      request._retry = true
      try {
        refreshPromise ??= refreshAccessToken().finally(() => { refreshPromise = null })
        const accessToken = await refreshPromise
        request.headers.Authorization = `Bearer ${accessToken}`
        return api(request)
      } catch (refreshError) {
        const refreshStatus = (refreshError as AxiosError).response?.status
        if (refreshStatus === 401 || refreshStatus === 403 || !localStorage.getItem('ktx.refreshToken')) {
          redirectToLogin()
        } else {
          // A temporary connection failure does not invalidate the user's session.
          await publishApiFeedback(refreshError, request._feedback)
          return Promise.reject(refreshError)
        }
      }
    } else if (!isAuthRequest && status === 401 && localStorage.getItem('ktx.accessToken')) {
      redirectToLogin()
    }
    if (error.code !== 'ERR_CANCELED') {
      if (error.response?.data instanceof Blob) {
        try { error.response.data = JSON.parse(await error.response.data.text()) } catch { /* use a safe fallback */ }
      }
      await publishApiFeedback(error, request?._feedback)
    }
    return Promise.reject(error)
  },
)
