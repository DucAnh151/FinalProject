// Ví: số dư, lịch sử, nạp tiền qua OTP
import http from '@/utils/http/axios'

export const getWallet = (userId, config) => http.get(`/wallet/${userId}`, config)
export const initiateTopup = (data) => http.post('/wallet/topup/initiate', data)
export const confirmTopup = (data) => http.post('/wallet/topup/confirm', data)
