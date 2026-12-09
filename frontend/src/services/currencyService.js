import apiClient from './apiClient'

export const currencyService = {
  list: () => apiClient.get('/currencies').then((r) => r.data),
}
