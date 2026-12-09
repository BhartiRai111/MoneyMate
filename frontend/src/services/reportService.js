import apiClient from './apiClient'

export const reportService = {
  monthly: (params) => apiClient.get('/reports/monthly', { params }).then((r) => r.data),
  tags: (from, to) => apiClient.get('/reports/tags', { params: { from, to } }).then((r) => r.data),
  yearly: (year) => apiClient.get('/reports/yearly', { params: { year } }).then((r) => r.data),
  // The CSV is fetched with the normal client (it carries the login token) and then saved as a file by the browser.
  exportCsv: (from, to) => apiClient.get('/reports/export', { params: { from, to }, responseType: 'blob' }).then((r) => r.data),
}
