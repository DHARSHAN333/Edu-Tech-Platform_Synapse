import api from './api'

// Examination & Proctoring — exam-proctoring-service via gateway /api/v1/exams
// Note: exam-scoped resources live under the literal /exams/exams/... path.
export const examService = {
  // Exam authoring & lifecycle
  getExams: () => api.get('/exams/exams'),
  createExam: (data) => api.post('/exams/exams', data),
  getExam: (examId) => api.get(`/exams/exams/${examId}`),
  updateExam: (examId, data) => api.put(`/exams/exams/${examId}`, data),
  publishExam: (examId) => api.post(`/exams/exams/${examId}/publish`),
  assignInstructor: (examId, data) => api.post(`/exams/exams/${examId}/assign-instructor`, data),

  // Questions
  addQuestion: (examId, data) => api.post(`/exams/exams/${examId}/questions`, data),
  getQuestions: (examId) => api.get(`/exams/exams/${examId}/questions`),
  deleteQuestion: (examId, questionId) => api.delete(`/exams/exams/${examId}/questions/${questionId}`),
  importQuestions: (examId, file) => {
    const fd = new FormData()
    fd.append('file', file)
    return api.post(`/exams/exams/${examId}/questions/import`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },
  downloadTemplate: () => api.get('/exams/exams/questions/template', { responseType: 'blob' }),

  // Windows
  createWindow: (examId, data) => api.post(`/exams/exams/${examId}/windows`, data),
  getWindows: (examId) => api.get(`/exams/exams/${examId}/windows`),

  // Registration & attempts
  register: (examId, data) => api.post(`/exams/exams/${examId}/registrations`, data),
  startAttempt: (examId, data) => api.post(`/exams/exams/${examId}/attempts`, data),
  submitAttempt: (examId, attemptId, data) => api.post(`/exams/exams/${examId}/attempts/${attemptId}/submit`, data),

  // Results
  getResults: (examId) => api.get(`/exams/exams/${examId}/results`),
  getMyResults: () => api.get('/exams/exams/results/mine'),
  publishResults: (examId) => api.post(`/exams/exams/${examId}/results/publish`),

  // Appeals
  getAppeals: () => api.get('/exams/appeals'),
  createAppeal: (data) => api.post('/exams/appeals', data),
  resolveAppeal: (appealId, data) => api.post(`/exams/appeals/${appealId}/resolve`, data),
}
