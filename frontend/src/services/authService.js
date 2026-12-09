import apiClient from './apiClient'

export const authService = {
  register: (data) => apiClient.post('/auth/register', data).then((r) => r.data),
  verifyOtp: (email, otp) => apiClient.post('/auth/verify-otp', { email, otp }).then((r) => r.data),
  resendOtp: (email) => apiClient.post('/auth/resend-otp', { email }).then((r) => r.data),
  login: (email, password) => apiClient.post('/auth/login', { email, password }).then((r) => r.data),
  logout: () => apiClient.post('/auth/logout').then((r) => r.data),
  forgotPassword: (email) => apiClient.post('/auth/forgot-password', { email }).then((r) => r.data),
  resetPassword: (data) => apiClient.post('/auth/reset-password', data).then((r) => r.data),
}
