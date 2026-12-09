// The backend always answers errors with { status, error, message, fieldErrors, lockedUntil, retryAfterSeconds }.
export const getApiError = (err) => err?.response?.data ?? null

export function getErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  if (!err?.response) return 'Cannot reach the server. Check your connection and try again.'
  return err.response.data?.message || fallback
}

export const getFieldErrors = (err) => err?.response?.data?.fieldErrors ?? {}
