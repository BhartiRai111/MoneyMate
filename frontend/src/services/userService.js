import apiClient from './apiClient'

export const userService = {
  getMe: () => apiClient.get('/users/me').then((r) => r.data),
  updateMe: (data) => apiClient.put('/users/me', data).then((r) => r.data),
  changePassword: (data) => apiClient.put('/users/me/password', data).then((r) => r.data),
  getSessions: () => apiClient.get('/users/me/sessions').then((r) => r.data),
  revokeSession: (id) => apiClient.delete(`/users/me/sessions/${id}`),
  revokeOtherSessions: () => apiClient.delete('/users/me/sessions/others'),
}
