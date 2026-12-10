import { useUiStore } from '@/store/modules/ui'
import * as fmt from '@/utils/format'

// Bản format gắn sẵn ngôn ngữ hiện tại (ui.locale) — dùng trực tiếp trong template/script của view.
export function useFormat() {
  const ui = useUiStore()
  return {
    formatPrice:      (p)  => fmt.formatPrice(p, ui.locale),
    formatPriceShort: (p)  => fmt.formatPriceShort(p),
    formatDateTime:   (dt) => fmt.formatDateTime(dt, ui.locale),
    formatDate:       (dt) => fmt.formatDate(dt, ui.locale),
    formatTime:       (dt) => fmt.formatTime(dt, ui.locale),
    formatDayLabel:   (d)  => fmt.formatDayLabel(d, ui.locale),
  }
}
