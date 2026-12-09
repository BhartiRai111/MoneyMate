import apiClient from './apiClient'

export const tagService = {
  list: () => apiClient.get('/tags').then((r) => r.data),
  create: (data) => apiClient.post('/tags', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/tags/${id}`, data).then((r) => r.data),
  remove: (id) => apiClient.delete(`/tags/${id}`),
}
