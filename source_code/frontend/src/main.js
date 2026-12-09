import { createApp } from 'vue'
import pinia from './store'
import router from './router'
import App from './App.vue'
import { useUiStore } from './store/modules/ui'
import './style/global.css'

const app = createApp(App)
app.use(pinia)
app.use(router)
app.mount('#app')

// Đồng bộ dark mode sau khi pinia đã active
useUiStore().init()
