import api, { clean } from './client'
export const usersApi = {
  list: (params) => api.get('/users', { params: clean(params) }).then((r) => r.data),
  create: (body) => api.post('/users', body).then((r) => r.data),
  update: (id, body) => api.put(`/users/${id}`, body).then((r) => r.data),
  approve: (id) => api.post(`/users/${id}/approve`).then((r) => r.data),
  reject: (id) => api.post(`/users/${id}/reject`).then((r) => r.data),
  enable: (id) => api.post(`/users/${id}/enable`).then((r) => r.data),
  disable: (id) => api.post(`/users/${id}/disable`).then((r) => r.data),
  resetPassword: (id, newPassword) => api.post(`/users/${id}/reset-password`, { newPassword }),
  lookup: (role) => api.get('/users/lookup', { params: clean({ role }) }).then((r) => r.data),
}
