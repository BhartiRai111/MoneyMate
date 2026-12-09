import apiClient from './apiClient'

export const dashboardService = {
  summary: (params) => apiClient.get('/dashboard/summary', { params }).then((r) => r.data),
  trends: (months = 6) => apiClient.get('/dashboard/trends', { params: { months } }).then((r) => r.data),
  categoryBreakdown: (params) => apiClient.get('/dashboard/category-breakdown', { params }).then((r) => r.data),
  recent: (limit = 5) => apiClient.get('/dashboard/recent', { params: { limit } }).then((r) => r.data),
}
