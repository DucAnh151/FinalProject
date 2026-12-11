import { createApp } from 'vue'
import pinia from './store'
import router from './router'
import App from './App.vue'
import { useUiStore } from './store/modules/ui'
import { useAuthStore } from './store/modules/auth'
import { listenCrossTabSync } from './store/modules/booking'
import './style/global.css'

// Khôi phục phiên (cookie HttpOnly) TRƯỚC khi router chạy guard lần đầu
async function bootstrap() {
  const app = createApp(App)
  app.use(pinia)
  await useAuthStore().restore()
  listenCrossTabSync()
  app.use(router)
  app.mount('#app')

  // Đồng bộ dark mode sau khi pinia đã active
  useUiStore().init()
}

bootstrap()
