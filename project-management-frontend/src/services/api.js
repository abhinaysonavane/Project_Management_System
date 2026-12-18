import axios from 'axios'

export const TOKEN_KEY = 'pms.accessToken'
export const USER_KEY = 'pms.user'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const requestUrl = error.config?.url || ''
    if (error.response?.status === 401 && !requestUrl.endsWith('/auth/login')) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      window.dispatchEvent(new Event('auth:unauthorized'))
    }
    return Promise.reject(error)
  },
)

export function updateUserStatus(id, active) {
  return api.patch(`/users/${id}/status`, { active })
}

export function getTaskComments(taskId) {
  return api.get(`/tasks/${taskId}/comments`)
}

export function createTaskComment(taskId, content) {
  return api.post(`/tasks/${taskId}/comments`, { content })
}

export function getProjectComments(projectId) {
  return api.get(`/projects/${projectId}/comments`)
}

export function createProjectComment(projectId, content) {
  return api.post(`/projects/${projectId}/comments`, { content })
}

export function getDailyWorkUpdates(filters = {}) {
  return api.get('/daily-updates', { params: filters })
}

export function createDailyWorkUpdate(update) {
  return api.post('/daily-updates', update)
}

export default api
