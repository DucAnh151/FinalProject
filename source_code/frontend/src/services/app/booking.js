// Giữ ghế, khai báo hành khách, hủy / hoàn thành đơn
import http from '@/utils/http/axios'

export const createBooking = (data) => http.post('/bookings', data)
export const getMyBookings = (config) => http.get('/bookings/my', config)
export const updatePassengers = (bookingId, data) => http.put(`/bookings/${bookingId}/passengers`, data)
export const cancelBooking = (bookingId, data) => http.post(`/bookings/${bookingId}/cancel`, data)
export const completeBooking = (bookingId, data) => http.post(`/bookings/${bookingId}/complete`, data)
