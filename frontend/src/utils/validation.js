// Same rules as the backend (RegisterRequest / ResetPasswordRequest).
const PASSWORD_REGEX = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export const PASSWORD_HINT = '8-72 characters, with at least one letter and one digit'

export const validateEmail = (email) => (EMAIL_REGEX.test(email.trim()) ? '' : 'Enter a valid email')

export const validatePassword = (password) => (PASSWORD_REGEX.test(password) ? '' : `Password must be ${PASSWORD_HINT}`)

export const validateOtp = (otp) => (/^\d{6}$/.test(otp) ? '' : 'Enter the 6-digit code')
