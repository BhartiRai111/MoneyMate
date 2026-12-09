import apiClient from './apiClient'

export const transactionService = {
  list: (params) => apiClient.get('/transactions', { params }).then((r) => r.data),
  create: (data) => apiClient.post('/transactions', data).then((r) => r.data),
  update: (id, data) => apiClient.put(`/transactions/${id}`, data).then((r) => r.data),
  remove: (id) => apiClient.delete(`/transactions/${id}`),
}
