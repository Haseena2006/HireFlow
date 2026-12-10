import api, { clean } from './client'
export const jobsApi = {
  list: (params) => api.get('/jobs', { params: clean(params) }).then((r) => r.data),
  get: (id) => api.get(`/jobs/${id}`).then((r) => r.data),
  create: (body) => api.post('/jobs', body).then((r) => r.data),
  update: (id, body) => api.put(`/jobs/${id}`, body).then((r) => r.data),
  action: (id, action) => api.post(`/jobs/${id}/${action}`).then((r) => r.data),
  remove: (id) => api.delete(`/jobs/${id}`),
  options: () => api.get('/jobs/options').then((r) => r.data),
  departments: () => api.get('/jobs/departments').then((r) => r.data),
}
