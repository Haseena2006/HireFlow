import api, { clean } from './client'

export const reportsApi = {
  summary: (params) => api.get('/reports/summary', { params: clean(params) }).then((r) => r.data),
  applications: (params) => api.get('/reports/applications', { params: clean(params) }).then((r) => r.data),
  candidates: (params) => api.get('/reports/candidates', { params: clean(params) }).then((r) => r.data),
  hiringRejection: (params) => api.get('/reports/hiring-rejection', { params: clean(params) }).then((r) => r.data),
  jobs: () => api.get('/reports/jobs').then((r) => r.data),
  departments: () => api.get('/reports/departments').then((r) => r.data),
  exportCsv: (params) => api.get('/reports/export/csv', { params: clean(params), responseType: 'blob' }).then((r) => r.data),
  exportExcel: (params) => api.get('/reports/export/excel', { params: clean(params), responseType: 'blob' }).then((r) => r.data),
}
