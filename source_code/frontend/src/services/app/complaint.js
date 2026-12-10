// Khiếu nại hoàn tiền (BR-20): khách gửi / xem của mình; admin duyệt, từ chối
import http from '@/utils/http/axios'

// data: { bookingId, type, reason, imageUrl, claimedAmount }
export const createComplaint = (data) => http.post('/complaints', data)
export const getMyComplaints = () => http.get('/complaints/my')

// Admin. params: { page (từ 1), size, q, status } → { items, total, page, size }
export const getAdminComplaints = (params) => http.get('/admin/complaints', { params })
export const getAdminComplaint = (id) => http.get(`/admin/complaints/${id}`)
export const approveComplaint = (id, data) => http.post(`/admin/complaints/${id}/approve`, data)
export const rejectComplaint = (id, data) => http.post(`/admin/complaints/${id}/reject`, data)
