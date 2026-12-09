import { defineStore } from 'pinia'
import vi from '@/locales/vi'
import en from '@/locales/en'

// ─── Store ────────────────────────────────────────────────────────────────────
export const useUiStore = defineStore('ui', {
  state: () => ({
    darkMode: localStorage.getItem('pam_dark') === 'true',
    locale:   localStorage.getItem('pam_locale') || 'vi',
  }),

  getters: {
    t: (state) => (state.locale === 'en' ? en : vi),
    isDark: (state) => state.darkMode,
    isEn:   (state) => state.locale === 'en',
  },

  actions: {
    toggleDark() {
      this.darkMode = !this.darkMode
      localStorage.setItem('pam_dark', String(this.darkMode))
      this._applyDark()
    },

    toggleLocale() {
      this.locale = this.locale === 'vi' ? 'en' : 'vi'
      localStorage.setItem('pam_locale', this.locale)
    },

    setLocale(loc) {
      this.locale = loc
      localStorage.setItem('pam_locale', loc)
    },

    // Call once on app mount to sync class with persisted state
    _applyDark() {
      if (this.darkMode) {
        document.documentElement.classList.add('dark')
      } else {
        document.documentElement.classList.remove('dark')
      }
    },

    init() {
      this._applyDark()
    },
  },
})