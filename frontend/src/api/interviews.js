import api, { clean } from './client'
export const interviewsApi = {
  list: (params) => api.get('/interviews', { params: clean(params) }).then((r) => r.data),
  calendar: (from, to) => api.get('/interviews/calendar', { params: { from, to } }).then((r) => r.data),
  summary: () => api.get('/interviews/summary').then((r) => r.data),
  get: (id) => api.get(`/interviews/${id}`).then((r) => r.data),
  create: (body) => api.post('/interviews', clean(body)).then((r) => r.data),
  reschedule: (id, body) => api.put(`/interviews/${id}/reschedule`, clean(body)).then((r) => r.data),
  cancel: (id, reason) => api.post(`/interviews/${id}/cancel`, { reason }).then((r) => r.data),
  submitFeedback: (id, body) => api.post(`/interviews/${id}/feedback`, body).then((r) => r.data),
  feedback: (id) => api.get(`/interviews/${id}/feedback`).then((r) => r.data),
}
