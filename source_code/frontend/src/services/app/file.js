// Upload ảnh (PNG/JPEG/WebP ≤ 2 MB) → backend lưu file và trả { url: '/uploads/...' }
import http from '@/utils/http/axios'

/**
 * @param {File} file - file ảnh người dùng chọn
 * @returns {Promise<{data: {url: string}}>}
 */
export const uploadImage = (file) => {
  const body = new FormData()
  body.append('file', file)
  return http.post('/files/images', body)
}
