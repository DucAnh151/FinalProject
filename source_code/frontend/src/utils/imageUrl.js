// Ảnh upload do backend lưu và phục vụ ở /uploads/... (cùng origin với API, khác origin frontend khi dev).
// Ảnh tĩnh của frontend (/images/...), data:, blob:, http(s): giữ nguyên.
const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:3001/api'

function backendOrigin() {
  try {
    return new URL(API_BASE, window.location.origin).origin
  } catch {
    return ''
  }
}

const ORIGIN = backendOrigin()

/**
 * Đổi đường dẫn ảnh lưu trong DB thành URL dùng được cho <img :src>.
 * @param {string|null|undefined} url
 * @returns {string}
 */
export function resolveImageUrl(url) {
  if (!url) return ''
  return url.startsWith('/uploads/') ? ORIGIN + url : url
}
