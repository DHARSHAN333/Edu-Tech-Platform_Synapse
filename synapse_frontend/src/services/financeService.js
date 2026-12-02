import api from './api'

// Finance & Billing (Internal Ledger) — finance-ledger-service via gateway /api/v1/finance
export const financeService = {
  // Invoices
  getInvoices: (params) => api.get('/finance/invoices', { params }),
  createInvoice: (data) => api.post('/finance/invoices', data),
  importInvoices: (rows) => api.post('/finance/invoices/import', rows),
  downloadInvoiceTemplate: () => api.get('/finance/invoices/template', { responseType: 'blob' }),
  getInvoice: (invoiceId) => api.get(`/finance/invoices/${invoiceId}`),
  voidInvoice: (invoiceId) => api.post(`/finance/invoices/${invoiceId}/void`),

  // Payments
  recordPayment: (data) => api.post('/finance/payments', data),
  getPayments: (params) => api.get('/finance/payments', { params }),
  getPayment: (paymentId) => api.get(`/finance/payments/${paymentId}`),

  // Refunds
  createRefund: (data) => api.post('/finance/refunds', data),
  getRefunds: () => api.get('/finance/refunds'),

  // Ledger / accounts
  getLedger: (studentId) => api.get(`/finance/students/${studentId}/ledger`),
  getBalance: (studentId) => api.get(`/finance/students/${studentId}/balance`, { silentError: true }),
  getStudentInvoices: (studentId) => api.get(`/finance/students/${studentId}/invoices`, { silentError: true }),

  // Scholarships
  applyScholarship: (data) => api.post('/finance/scholarships', data),
  getScholarships: () => api.get('/finance/scholarships'),
}
