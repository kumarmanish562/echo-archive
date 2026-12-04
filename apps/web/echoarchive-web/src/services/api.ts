import axios from 'axios'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Response interceptor
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('token')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

// API Methods
export const apiClient = {
  // Auth
  login: (email: string, password: string) => api.post('/auth/login', { email, password }),
  register: (data: any) => api.post('/users/register', data),
  
  // System
  getSystemStatus: () => api.get('/system/status'),
  
  // Collections
  getCollections: (orgId?: string) => api.get('/collections', { params: { orgId } }),
  getCollection: (id: string) => api.get(`/collections/${id}`),
  createCollection: (data: any) => api.post('/collections', data),
  updateCollection: (id: string, data: any) => api.put(`/collections/${id}`, data),
  deleteCollection: (id: string) => api.delete(`/collections/${id}`),
  
  // Records
  getRecords: (collectionId?: string) => api.get('/records', { params: { collectionId } }),
  getRecord: (id: string) => api.get(`/records/${id}`),
  createRecord: (data: any) => api.post('/records', data),
  updateRecord: (id: string, data: any) => api.put(`/records/${id}`, data),
  deleteRecord: (id: string) => api.delete(`/records/${id}`),
  
  // Search (Phase 09 Hybrid default)
  search: (query: string, filters?: Record<string, unknown>) =>
    api.post('/search', { query, mode: 'HYBRID', ...filters }),
  
  // Media
  uploadMedia: (file: File, collectionId: string) => {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('collectionId', collectionId)
    return api.post('/media/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
}