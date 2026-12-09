// Tìm chuyến, sơ đồ ghế, điểm đón/trả
import http from '@/utils/http/axios'

export const getProvinces = (config) => http.get('/trips/provinces', config)
export const searchTrips = (config) => http.get('/trips/search', config)
export const getSeatMap = (tripId, config) => http.get(`/trips/${tripId}/seat-map`, config)
export const getTripStops = (tripId, config) => http.get(`/trips/${tripId}/stops`, config)
