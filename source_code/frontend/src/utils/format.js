// Hàm format dùng chung (tiền VNĐ, ngày giờ). locale: 'vi' | 'en' (ui.locale).

const localeTag = (locale) => (locale === 'vi' ? 'vi-VN' : 'en-US')

/**
 * Tiền VNĐ kèm đơn vị: 150.000đ (vi) / 150,000 VND (en).
 * @param {number|string} p - số tiền (VNĐ)
 * @param {string} locale
 */
export function formatPrice(p, locale = 'vi') {
  if (!p) return locale === 'vi' ? '0đ' : '0 VND'
  return parseInt(p || 0).toLocaleString(localeTag(locale)) + (locale === 'vi' ? 'đ' : ' VND')
}

/** Tiền rút gọn cho nhãn biểu đồ: 1.5M / 200K. */
export function formatPriceShort(p) {
  if (p >= 1_000_000) return (p / 1_000_000).toFixed(1) + 'M'
  if (p >= 1_000)     return (p / 1_000).toFixed(0) + 'K'
  return String(p)
}

/** Ngày giờ: dd/MM/yyyy HH:mm. */
export function formatDateTime(dt, locale = 'vi') {
  if (!dt) return '—'
  return new Date(dt).toLocaleString(localeTag(locale), {
    day: '2-digit', month: '2-digit', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  })
}

/** Chỉ ngày. */
export function formatDate(dt, locale = 'vi') {
  if (!dt) return '—'
  return new Date(dt).toLocaleDateString(localeTag(locale))
}

/** Ngày kèm thứ viết tắt (bảng top ngày doanh thu). */
export function formatDayLabel(day, locale = 'vi') {
  if (!day) return '—'
  return new Date(day).toLocaleDateString(localeTag(locale), {
    weekday: 'short', day: '2-digit', month: '2-digit', year: 'numeric'
  })
}

/** Giờ:phút (không có dữ liệu → chuỗi rỗng). */
export function formatTime(dt, locale = 'vi') {
  if (!dt) return ''
  return new Date(dt).toLocaleTimeString(localeTag(locale), { hour: '2-digit', minute: '2-digit' })
}
