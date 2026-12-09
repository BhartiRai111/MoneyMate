import apiClient from './apiClient'

export const notificationService = {
  list: (params) => apiClient.get('/notifications', { params }).then((r) => r.data),
  unreadCount: () => apiClient.get('/notifications/unread-count').then((r) => r.data.count),
  markRead: (id) => apiClient.patch(`/notifications/${id}/read`),
  markAllRead: () => apiClient.patch('/notifications/read-all'),
}
