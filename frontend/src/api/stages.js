import api from './client'
export const stagesApi = {
  list: () => api.get('/stages').then((r) => r.data),
  update: (id, body) => api.put(`/stages/${id}`, body).then((r) => r.data),
}
