import api from './client'
export const authApi = {
  login: (body) => api.post('/auth/login', body).then((r) => r.data),
  register: (body) => api.post('/auth/register', body).then((r) => r.data),
  logout: () => api.post('/auth/logout'),
  me: () => api.get('/auth/me').then((r) => r.data),
  updateMe: (body) => api.put('/auth/me', body).then((r) => r.data),
  changePassword: (body) => api.post('/auth/change-password', body),
}
