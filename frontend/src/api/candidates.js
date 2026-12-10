import api, { clean } from './client'
export const candidatesApi = {
  list: (params) => api.get('/candidates', { params: clean(params) }).then((r) => r.data),
  get: (id) => api.get(`/candidates/${id}`).then((r) => r.data),
  create: (body) => api.post('/candidates', body).then((r) => r.data),
  update: (id, body) => api.put(`/candidates/${id}`, body).then((r) => r.data),
  notes: (id) => api.get(`/candidates/${id}/notes`).then((r) => r.data),
  addNote: (id, body) => api.post(`/candidates/${id}/notes`, body).then((r) => r.data),
  deleteNote: (noteId) => api.delete(`/notes/${noteId}`),
  resumes: (id) => api.get(`/candidates/${id}/resumes`).then((r) => r.data),
  uploadResume: (id, file, onProgress) => {
    const form = new FormData()
    form.append('file', file)
    return api
      .post(`/candidates/${id}/resumes`, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress: (e) => onProgress && e.total && onProgress(Math.round((e.loaded / e.total) * 100)),
      })
      .then((r) => r.data)
  },
  deleteResume: (resumeId) => api.delete(`/resumes/${resumeId}`),
  /** Authenticated fetch of a resume as a Blob (the JWT cannot be sent via a plain <a href>). */
  resumeBlob: (resumeId, inline = false) =>
    api.get(`/resumes/${resumeId}/download`, { params: { inline }, responseType: 'blob' }).then((r) => r.data),
}
