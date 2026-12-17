// Upload ảnh (PNG/JPEG/WebP ≤ 2 MB) → backend lưu file và trả { url: '/uploads/...' }
import http from '@/utils/http/axios'

/**
 * @param {File} file - file ảnh người dùng chọn
 * @returns {Promise<{data: {url: string}}>}
 */
export const uploadImage = (file) => {
  const body = new FormData()
  body.append('file', file)
  // Instance mặc định Content-Type JSON → axios sẽ đổi FormData thành JSON; ghi đè để gửi multipart
  // (trình duyệt tự thêm boundary)
  return http.post('/files/images', body, { headers: { 'Content-Type': 'multipart/form-data' } })
}
