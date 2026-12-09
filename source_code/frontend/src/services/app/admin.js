// Quản trị: nhà xe, xe, chuyến, người dùng, báo cáo
import http from '@/utils/http/axios'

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
export const getTrips = (config) => http.get('/admin/trips', config)
export const createTrip = (data) => http.post('/admin/trips', data)
export const updateTrip = (id, data) => http.put(`/admin/trips/${id}`, data)
export const deleteTrip = (id, config) => http.delete(`/admin/trips/${id}`, config)

// Người dùng (BR-14: chỉ CUSTOMER / DRIVER)
export const getUsers = (config) => http.get('/admin/users', config)
export const createUser = (data) => http.post('/admin/users', data)
export const updateUser = (id, data) => http.put(`/admin/users/${id}`, data)
export const resetUserPassword = (id, data) => http.put(`/admin/users/${id}/reset-password`, data)
export const updateUserRole = (id, data) => http.put(`/admin/users/${id}/role`, data)
export const topupUser = (id, data) => http.post(`/admin/users/${id}/topup`, data)
export const upgradeUserVip = (id, data) => http.put(`/admin/users/${id}/vip`, data)
export const deleteUser = (id, config) => http.delete(`/admin/users/${id}`, config)

// Báo cáo
export const getBookings = (config) => http.get('/admin/bookings', config)
export const getPayments = (config) => http.get('/admin/payments', config)
export const getStats = (config) => http.get('/admin/stats', config)
