// Dữ liệu trang chủ
import http from '@/utils/http/axios'

export const getPopularRoutes = (config) => http.get('/landing/popular-routes', config)
export const getFeaturedOperators = (config) => http.get('/landing/operators', config)
export const getLandingStats = (config) => http.get('/landing/stats', config)
export const getBanners = (config) => http.get('/landing/banners', config)
