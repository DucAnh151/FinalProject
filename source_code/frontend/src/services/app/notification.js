// Hộp thư thông báo của người dùng đang đăng nhập (PYC-01 §3.4)
import http from '@/utils/http/axios'

export const getNotifications = (params) => http.get('/notifications', { params })
export const getUnreadCount = () => http.get('/notifications/unread-count')
export const markNotificationRead = (id) => http.put(`/notifications/${id}/read`)
export const markAllNotificationsRead = () => http.put('/notifications/read-all')
