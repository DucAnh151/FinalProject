// Đăng ký, đăng nhập, hồ sơ cá nhân
import http from '@/utils/http/axios'

export const login = (data) => http.post('/auth/login', data)
export const register = (data) => http.post('/auth/register', data)
export const updateProfile = (data) => http.put('/auth/profile', data)
export const changePassword = (data) => http.put('/auth/change-password', data)
export const updateAvatar = (data) => http.put('/auth/avatar', data)
export const getMe = (config) => http.get('/auth/me', config)
export const logout = () => http.post('/auth/logout')
export const forgotPassword = (data) => http.post('/auth/forgot-password', data)
export const resetPassword = (data) => http.post('/auth/reset-password', data)
