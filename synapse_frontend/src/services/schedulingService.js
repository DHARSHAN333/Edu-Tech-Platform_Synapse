import api from './api'

// Scheduling & Resource Management — scheduling-service via gateway /api/v1/scheduling
export const schedulingService = {
  // Terms & calendar
  getTerms: () => api.get('/scheduling/terms'),
  createTerm: (data) => api.post('/scheduling/terms', data),
  getTerm: (termId) => api.get(`/scheduling/terms/${termId}`),
  updateTerm: (termId, data) => api.put(`/scheduling/terms/${termId}`, data),
  deleteTerm: (termId) => api.delete(`/scheduling/terms/${termId}`),
  getCalendar: (termId) => api.get(`/scheduling/terms/${termId}/calendar`),
  updateCalendar: (termId, data) => api.put(`/scheduling/terms/${termId}/calendar`, data),

  // Rooms & resources
  getRooms: () => api.get('/scheduling/rooms'),
  createRoom: (data) => api.post('/scheduling/rooms', data),
  getRoom: (roomId) => api.get(`/scheduling/rooms/${roomId}`),
  updateRoom: (roomId, data) => api.put(`/scheduling/rooms/${roomId}`, data),
  getResources: () => api.get('/scheduling/resources'),
  createResource: (data) => api.post('/scheduling/resources', data),
  updateResource: (resourceId, data) => api.put(`/scheduling/resources/${resourceId}`, data),

  // Schedules
  getSchedules: (params) => api.get('/scheduling/schedules', { params }),
  createSchedule: (data) => api.post('/scheduling/schedules', data),
  getSchedule: (scheduleId) => api.get(`/scheduling/schedules/${scheduleId}`),
  updateSchedule: (scheduleId, data) => api.put(`/scheduling/schedules/${scheduleId}`, data),
  validateSchedule: (scheduleId) => api.post(`/scheduling/schedules/${scheduleId}/validate`),

  // Reservations
  getReservations: (params) => api.get('/scheduling/reservations', { params }),
  createReservation: (data) => api.post('/scheduling/reservations', data),
  approveReservation: (reservationId) => api.post(`/scheduling/reservations/${reservationId}/approve`),
  rejectReservation: (reservationId) => api.post(`/scheduling/reservations/${reservationId}/reject`),
  cancelReservation: (reservationId) => api.delete(`/scheduling/reservations/${reservationId}`),
}
