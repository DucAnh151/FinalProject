// Trang Quy định: đọc công khai, admin sửa
import http from '@/utils/http/axios'

export const getPolicies = () => http.get('/policies')
export const getPolicy = (slug) => http.get(`/policies/${slug}`)
export const updatePolicy = (slug, data) => http.put(`/admin/policies/${slug}`, data)
