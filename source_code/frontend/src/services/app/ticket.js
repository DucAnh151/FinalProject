// Soát vé QR
import http from '@/utils/http/axios'

export const checkInTicket = (data) => http.post('/tickets/check-in', data)
