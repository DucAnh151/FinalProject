import { defineStore } from 'pinia'
import * as authApi from '@/domains/pam/auth'
import { useBookingStore } from '@/store/modules/booking'

// L-10: phiên nằm trong cookie HttpOnly do backend quản lý; store chỉ giữ thông tin user trong bộ nhớ.
// Mở/tải lại trang → restore() hỏi /auth/me để biết còn đăng nhập không.
export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,
  }),

  getters: {
    isLoggedIn: (state) => !!state.user,
    isAdmin:    (state) => state.user?.role === 'ADMIN',
    isDriver:   (state) => state.user?.role === 'DRIVER',
    isCustomer: (state) => state.user?.role === 'CUSTOMER',
  },

  actions: {
    async restore() {
      try {
        const res = await authApi.getMe()
        this.setUser(res.data)
      } catch {
        // 401 = chưa đăng nhập / phiên hết hạn → chế độ khách
        this.user = null
      }
    },

    // Tải lại số dư / hạng VIP sau giao dịch; lỗi mạng thì giữ user hiện tại
    // (401 thật đã được interceptor xử lý → về /login).
    async refreshUser() {
      try {
        const res = await authApi.getMe()
        this.setUser(res.data)
      } catch (err) {
        console.error('[Auth] Không tải lại được thông tin user:', err.response?.status ?? err.message)
      }
    },

    async login(identifier, password) {
      const res = await authApi.login({ identifier, password })
      this.setUser(res.data.user)
      return res.data
    },

    // Đăng ký xong backend đã đặt cookie phiên → coi như đã đăng nhập
    async register(fullName, phone, email, password) {
      const res = await authApi.register({ fullName, phone, email, password })
      this.setUser(res.data.user)
      return res.data
    },

    async updateProfile(payload) {
      const res = await authApi.updateProfile({
        userId: this.user.id,
        ...payload,
      })
      this.setUser(res.data.user)
      return res.data
    },
    
    async changePassword(currentPassword, newPassword) {
      const res = await authApi.changePassword({
        userId: this.user.id,
        currentPassword,
        newPassword,
      });
      return res.data;
    },

    async updateAvatar(avatarUrl) {
      const res = await authApi.updateAvatar({
        userId: this.user.id,
        avatarUrl,
      });
      this.setUser(res.data.user);
      return res.data;
    },

    setUser(user) {
      this.user = user ? { ...user } : null
    },

    // Backend tăng token_version + xoá cookie → mọi phiên của user mất hiệu lực
    async logout() {
      try {
        await authApi.logout()
      } finally {
        this.user = null
        // Xoá luồng đặt vé đang dở (localStorage['pam_booking']) để không rò sang tài khoản khác
        useBookingStore().clear()
      }
    }
  }
})
