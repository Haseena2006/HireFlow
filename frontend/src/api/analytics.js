import api from './client'
export const analyticsApi = {
  overview: (days = 90) => api.get('/analytics/overview', { params: { days } }).then((r) => r.data),
}
export const searchApi = {
  search: (q) => api.get('/search', { params: { q } }).then((r) => r.data),
}
