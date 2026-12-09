import apiClient from './apiClient'

export const categoryService = {
  list: (params) => apiClient.get('/categories', { params }).then((r) => r.data),
  create: (data) => apiClient.post('/categories', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/categories/${id}`, data).then((r) => r.data),
  remove: (id) => apiClient.delete(`/categories/${id}`),
  restore: (id) => apiClient.patch(`/categories/${id}/restore`).then((r) => r.data),
}
