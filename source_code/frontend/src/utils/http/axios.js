import axios from 'axios'

// Axios instance duy nhất của app — mọi service trong services/app/* đi qua đây
const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:3001/api',
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' }
})

// Gắn JWT do backend cấp khi đăng nhập/đăng ký (lưu trong session pam_user)
http.interceptors.request.use(config => {
  const user = JSON.parse(sessionStorage.getItem('pam_user') || 'null')
  if (user?.token) {
    config.headers.Authorization = `Bearer ${user.token}`
  }
  return config
})

// 401 = phiên hết hạn → về trang đăng nhập.
// Riêng API đăng nhập/đăng ký: 401 là sai tài khoản/mật khẩu, để màn hình tự hiện lỗi.
const AUTH_ENDPOINTS = ['/auth/login', '/auth/register']

http.interceptors.response.use(
  res => res,
  err => {
    const isAuthCall = AUTH_ENDPOINTS.some(path => err.config?.url?.endsWith(path))
    if (err.response?.status === 401 && !isAuthCall) {
      sessionStorage.removeItem('pam_user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default http
