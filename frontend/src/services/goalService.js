import apiClient from './apiClient'

export const goalService = {
  list: () => apiClient.get('/goals').then((r) => r.data),
  get: (id) => apiClient.get(`/goals/${id}`).then((r) => r.data),
  create: (data) => apiClient.post('/goals', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/goals/${id}`, data).then((r) => r.data),
  deposit: (id, data) => apiClient.post(`/goals/${id}/deposit`, data).then((r) => r.data),
  withdraw: (id, data) => apiClient.post(`/goals/${id}/withdraw`, data).then((r) => r.data),
  archive: (id) => apiClient.patch(`/goals/${id}/archive`).then((r) => r.data),
  restore: (id) => apiClient.patch(`/goals/${id}/restore`).then((r) => r.data),
  remove: (id) => apiClient.delete(`/goals/${id}`),
}
