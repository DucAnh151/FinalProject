// Thanh toán PIN + OTP, tiền mặt, PIN thanh toán
import http from '@/utils/http/axios'

export const initiatePayment = (data) => http.post('/payments/initiate', data)
export const confirmPayment = (data) => http.post('/payments/confirm', data)
export const setPaymentPin = (data) => http.post('/payments/set-pin', data)
