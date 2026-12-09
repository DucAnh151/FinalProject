// Tài xế: chuyến được phân công, danh sách hành khách, thu tiền mặt
import http from '@/utils/http/axios'

export const getDriverTrips = (config) => http.get('/driver/trips', config)
export const getManifest = (tripId, config) => http.get(`/driver/trips/${tripId}/manifest`, config)
export const confirmCash = (bookingId, data) => http.put(`/driver/bookings/${bookingId}/confirm-cash`, data)
export const completeTrip = (tripId, data) => http.put(`/driver/trips/${tripId}/complete`, data)
