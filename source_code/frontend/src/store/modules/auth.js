import { defineStore } from 'pinia'
import * as authApi from '@/domains/pam/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: JSON.parse(sessionStorage.getItem('pam_user') || 'null'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.user,
    isAdmin:    (state) => state.user?.role === 'ADMIN',
    isDriver:   (state) => state.user?.role === 'DRIVER',
    isCustomer: (state) => state.user?.role === 'CUSTOMER',
  },

  actions: {
    async login(identifier, password) {
      const res = await authApi.login({ identifier, password })
      this.setUser(res.data.user)
      return res.data
    },

    async register(fullName, phone, email, password) {
      const res = await authApi.register({ fullName, phone, email, password })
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

    // Các API hồ sơ/ví không trả token → giữ lại JWT đang có của phiên
    setUser(user) {
      this.user = { ...user, token: user?.token ?? this.user?.token }
      sessionStorage.setItem('pam_user', JSON.stringify(this.user))
    },

    logout() {
      this.user = null
      sessionStorage.removeItem('pam_user')
    }
  }
})
