import axios from 'axios'

const createApi = (baseURL) => {
  const api = axios.create({
    baseURL,
    headers: { 'Content-Type': 'application/json' },
  })

  api.interceptors.request.use((config) => {
    const token = localStorage.getItem('token')
    if (token) config.headers.Authorization = `Bearer ${token}`
    return config
  })

  api.interceptors.response.use(
    (response) => response,
    (error) => {
      if (error.response?.status === 401) {
        localStorage.removeItem('token')
        if (window.location.pathname !== '/login') {
          window.location.href = '/login'
        }
      }
      return Promise.reject(error)
    },
  )

  return api
}

export const authApi = createApi('/api/auth')
export const customerApi = createApi('/api/customer')
export const invoiceApi = createApi('/api/invoices')
export const productApi = createApi('/api/products')
export const paymentApi = createApi('/api/payments')
export const reminderApi = createApi('http://localhost:8085/api/reminders')

export function getApiError(error, fallback = 'Unable to complete the request.') {
  const responseData = error.response?.data
  const backendMessage = typeof responseData === 'string'
    ? responseData
    : responseData?.error || responseData?.message
  return backendMessage || (error.code === 'ERR_NETWORK' ? 'Cannot reach the backend service.' : fallback)
}
