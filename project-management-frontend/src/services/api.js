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

export function getProjectMilestones(projectId) {
  return api.get(`/projects/${projectId}/milestones`)
}

export function createProjectMilestone(projectId, milestone) {
  return api.post(`/projects/${projectId}/milestones`, milestone)
}

export function updateProjectMilestone(projectId, milestoneId, milestone) {
  return api.put(`/projects/${projectId}/milestones/${milestoneId}`, milestone)
}

export function setProjectMilestoneCompletion(projectId, milestoneId, completed) {
  return api.patch(`/projects/${projectId}/milestones/${milestoneId}`, { completed })
}

export function deleteProjectMilestone(projectId, milestoneId) {
  return api.delete(`/projects/${projectId}/milestones/${milestoneId}`)
}

export function getProjectDocuments(projectId) {
  return api.get(`/projects/${projectId}/documents`)
}

export function getActivityLogs(filters = {}) {
  return api.get('/activity-logs', { params: filters })
}

export function getTaskStatusHistory(taskId) {
  return api.get(`/tasks/${taskId}/status-history`)
}

export function uploadProjectDocument(projectId, file) {
  const formData = new FormData()
  formData.append('file', file)
  return api.post(`/projects/${projectId}/documents`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}

export function downloadProjectDocument(projectId, documentId) {
  return api.get(`/projects/${projectId}/documents/${documentId}/download`, { responseType: 'blob' })
}

export function deleteProjectDocument(projectId, documentId) {
  return api.delete(`/projects/${projectId}/documents/${documentId}`)
}

export default api
