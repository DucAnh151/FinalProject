import axios from 'axios'

// Axios instance duy nhất của app — mọi service trong services/app/* đi qua đây
const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:3001/api',
  timeout: 10000,
  headers: { 'Content-Type': 'application/json' },
  // L-10: JWT nằm trong cookie HttpOnly do backend đặt — JS không đọc được, trình duyệt tự gửi kèm
  withCredentials: true,
})

// 401 = phiên hết hạn / đã đăng xuất ở nơi khác → về trang đăng nhập.
// Riêng các API dưới đây 401 là kết quả bình thường (sai mật khẩu, chưa đăng nhập) → để màn hình tự xử lý.
const AUTH_ENDPOINTS = ['/auth/login', '/auth/register', '/auth/me', '/auth/logout']

http.interceptors.response.use(
  res => res,
  err => {
    const url = err.config?.url || ''
    const isAuthCall = AUTH_ENDPOINTS.some(path => url.split('?')[0].endsWith(path))
    if (err.response?.status === 401 && !isAuthCall && window.location.pathname !== '/login') {
      // Xoá luồng đặt vé dở — gỡ thẳng key localStorage để không import store (tránh vòng phụ thuộc)
      localStorage.removeItem('pam_booking')
      // Tải lại trang để xoá trạng thái đăng nhập đang giữ trong bộ nhớ
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export default http
