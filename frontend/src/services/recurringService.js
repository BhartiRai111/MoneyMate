import apiClient from './apiClient'

export const recurringService = {
  list: () => apiClient.get('/recurring').then((r) => r.data),
  upcoming: (days = 30) => apiClient.get('/recurring/upcoming', { params: { days } }).then((r) => r.data),
  create: (data) => apiClient.post('/recurring', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/recurring/${id}`, data).then((r) => r.data),
  pause: (id) => apiClient.patch(`/recurring/${id}/pause`).then((r) => r.data),
  resume: (id) => apiClient.patch(`/recurring/${id}/resume`).then((r) => r.data),
  remove: (id) => apiClient.delete(`/recurring/${id}`),
  pay: (id, data) => apiClient.post(`/recurring/${id}/pay`, data).then((r) => r.data),
}
