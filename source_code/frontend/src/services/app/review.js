// Đánh giá chuyến đi
import http from '@/utils/http/axios'

export const createReview = (data) => http.post('/reviews', data)
export const getRecentReviews = (config) => http.get('/reviews/recent', config)
