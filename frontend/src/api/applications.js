import api, { clean } from './client'
export const applicationsApi = {
  list: (params) => api.get('/applications', { params: clean(params) }).then((r) => r.data),
  create: (body) => api.post('/applications', body).then((r) => r.data),
  moveStage: (id, stage, comment) =>
    api.put(`/applications/${id}/stage`, clean({ stage, comment })).then((r) => r.data),
  history: (id) => api.get(`/applications/${id}/history`).then((r) => r.data),
  pipeline: (params) => api.get('/pipeline', { params: clean(params) }).then((r) => r.data),
}
