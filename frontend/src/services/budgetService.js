import apiClient from './apiClient'

export const budgetService = {
  list: (params) => apiClient.get('/budgets', { params }).then((r) => r.data),
  create: (data) => apiClient.post('/budgets', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/budgets/${id}`, data).then((r) => r.data),
  remove: (id) => apiClient.delete(`/budgets/${id}`),
}
