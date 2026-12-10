import api, { clean } from './client'
export const notificationsApi = {
  list: (params) => api.get('/notifications', { params: clean(params) }).then((r) => r.data),
  unreadCount: () => api.get('/notifications/unread-count').then((r) => r.data.count),
  markRead: (id) => api.post(`/notifications/${id}/read`),
  markAllRead: () => api.post('/notifications/read-all').then((r) => r.data),
}
