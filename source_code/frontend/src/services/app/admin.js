// Quản trị: nhà xe, xe, chuyến, lịch chạy, người dùng, thông báo, báo cáo
import http from '@/utils/http/axios'

// Tổng quan (4 thẻ đầu trang): { operatorCount, tripCount, bookingCount, revenue }
export const getOverview = (config) => http.get('/admin/overview', config)

// Nhà xe
export const getOperators = (config) => http.get('/admin/operators', config)
export const getOperatorDetail = (id, config) => http.get(`/admin/operators/${id}`, config)
export const createOperator = (data) => http.post('/admin/operators', data)
export const updateOperator = (id, data) => http.put(`/admin/operators/${id}`, data)

// Tuyến, loại xe, xe
export const getRoutes = (config) => http.get('/admin/routes', config)
export const getVehicleTypes = (config) => http.get('/admin/vehicle-types', config)
export const createVehicleType = (data) => http.post('/admin/vehicle-types', data)
export const getVehicles = (config) => http.get('/admin/vehicles', config)
export const createVehicle = (data) => http.post('/admin/vehicles', data)
export const deleteVehicle = (id, config) => http.delete(`/admin/vehicles/${id}`, config)

// Chuyến xe
// params: { page (từ 1), size, q, status } → { items, total, page, size }
export const getTrips = (params) => http.get('/admin/trips', { params })
export const createTrip = (data) => http.post('/admin/trips', data)
export const updateTrip = (id, data) => http.put(`/admin/trips/${id}`, data)
export const deleteTrip = (id, config) => http.delete(`/admin/trips/${id}`, config)

// Lịch chạy cố định (BR-21)
export const getSchedules = () => http.get('/admin/trip-schedules')
export const createSchedule = (data) => http.post('/admin/trip-schedules', data)
export const updateSchedule = (id, data) => http.put(`/admin/trip-schedules/${id}`, data)
export const deleteSchedule = (id) => http.delete(`/admin/trip-schedules/${id}`)
export const generateScheduleTrips = (id) => http.post(`/admin/trip-schedules/${id}/generate`)

// Gửi thông báo: { target: ALL_CUSTOMERS | ALL_DRIVERS | ALL | USER, userId?, title, content }
export const sendNotification = (data) => http.post('/admin/notifications', data)

// Người dùng (BR-14: chỉ CUSTOMER / DRIVER)
// params: { page (từ 1), size, q, role, status: ACTIVE | INACTIVE } → { items, total, page, size }
export const getUsers = (params) => http.get('/admin/users', { params })
export const createUser = (data) => http.post('/admin/users', data)
export const updateUser = (id, data) => http.put(`/admin/users/${id}`, data)
export const resetUserPassword = (id, data) => http.put(`/admin/users/${id}/reset-password`, data)
export const updateUserRole = (id, data) => http.put(`/admin/users/${id}/role`, data)
export const topupUser = (id, data) => http.post(`/admin/users/${id}/topup`, data)
export const upgradeUserVip = (id, data) => http.put(`/admin/users/${id}/vip`, data)
export const deleteUser = (id, config) => http.delete(`/admin/users/${id}`, config)
export const unlockUser = (id) => http.post(`/admin/users/${id}/unlock`)

// Báo cáo
export const getBookings = (params) => http.get('/admin/bookings', { params })
export const getPayments = (params) => http.get('/admin/payments', { params })
export const getStats = (config) => http.get('/admin/stats', config)
