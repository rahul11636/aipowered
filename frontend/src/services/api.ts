import axios, { AxiosError } from 'axios'
import toast from 'react-hot-toast'
import { useAuthStore } from '@/store/authStore'

const api = axios.create({
  baseURL: 'http://localhost:8080/api/v1',
  timeout: 60000,
  headers: { 'Content-Type': 'application/json' },
})

// Request interceptor - attach token from store
api.interceptors.request.use(
  (config) => {
    const token = useAuthStore.getState().token
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    } else {
      // Remove auth header if no token
      delete config.headers.Authorization
    }
    return config
  },
  (error) => Promise.reject(error)
)

// Response interceptor - handle errors
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<{ message: string; errorCode: string }>) => {
    const originalRequest = error.config as typeof error.config & { _retry?: boolean }

    // Handle 401 Unauthorized - try to refresh token
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true
      const refreshToken = useAuthStore.getState().refreshToken

      if (refreshToken) {
        try {
          const { data } = await axios.post('http://localhost:8080/api/v1/auth/refresh', { refreshToken })
          useAuthStore.getState().setTokens(data.data.accessToken, data.data.refreshToken)
          originalRequest.headers!.Authorization = `Bearer ${data.data.accessToken}`
          return api(originalRequest)
        } catch {
          useAuthStore.getState().logout()
          window.location.href = '/auth'
        }
      } else {
        useAuthStore.getState().logout()
        window.location.href = '/auth'
      }
    }

    // Handle 403 Forbidden - invalid or expired token
    if (error.response?.status === 403) {
      useAuthStore.getState().logout()
      window.location.href = '/auth'
    }

    const message = error.response?.data?.message || error.message || 'Something went wrong'
    if (error.response?.status !== 401 && error.response?.status !== 403) {
      toast.error(message)
    }

    return Promise.reject(error)
  }
)

export default api

// Auth API
export const authAPI = {
  register: (data: { fullName: string; email: string; password: string }) =>
    api.post('/auth/register', data).then(r => r.data.data),
  login: (data: { email: string; password: string }) =>
    api.post('/auth/login', data).then(r => r.data.data),
  refresh: (refreshToken: string) =>
    api.post('/auth/refresh', { refreshToken }).then(r => r.data.data),
}

// Documents API
export const documentsAPI = {
  upload: (file: File, onProgress?: (progress: number) => void) => {
    const form = new FormData()
    form.append('file', file)
    return api.post('/documents/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (e) => {
        if (e.total) onProgress?.(Math.round((e.loaded * 100) / e.total))
      },
    }).then(r => r.data.data)
  },
  getAll: (page = 0, size = 20) =>
    api.get('/documents', { params: { page, size } }).then(r => r.data.data),
  getOne: (id: string) =>
    api.get(`/documents/${id}`).then(r => r.data.data),
  delete: (id: string) =>
    api.delete(`/documents/${id}`).then(r => r.data),
  summarize: (id: string) =>
    api.post(`/documents/${id}/summarize`).then(r => r.data.data),
}

// Chat API
export const chatAPI = {
  chat: (data: { message: string; conversationId?: string; documentIds?: string[] }) =>
    api.post('/chat', data).then(r => r.data.data),
  getConversations: (page = 0, size = 20) =>
    api.get('/chat/conversations', { params: { page, size } }).then(r => r.data.data),
  getConversation: (id: string) =>
    api.get(`/chat/conversations/${id}`).then(r => r.data.data),
  deleteConversation: (id: string) =>
    api.delete(`/chat/conversations/${id}`).then(r => r.data),
}

// SSE Streaming
export const createChatStream = (
  data: { message: string; conversationId?: string; documentIds?: string[] },
  onChunk: (text: string) => void,
  onDone: () => void,
  onError: (err: Error) => void
) => {
  const token = useAuthStore.getState().token
  const url = 'http://localhost:8080/api/v1/chat/stream'

  fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`,
      'Accept': 'text/event-stream',
    },
    body: JSON.stringify(data),
  }).then(async (response) => {
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }
    const reader = response.body?.getReader()
    const decoder = new TextDecoder()

    while (true) {
      const { done, value } = await reader!.read()
      if (done) { onDone(); break }

      const chunk = decoder.decode(value)
      const lines = chunk.split('\n')

      for (const line of lines) {
        if (line.startsWith('data:')) {
          const data = line.substring(5).trim()
          if (data === '[DONE]') { onDone(); return }
          if (data && data !== '') onChunk(data)
        } else if (line.startsWith('event: done')) {
          onDone(); return
        }
      }
    }
  }).catch(onError)
}
