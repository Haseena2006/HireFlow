import api from './client'

export const adminApi = {
  overview: (days = 90) => api.get('/admin/overview', { params: { days } }).then((r) => r.data),
}
