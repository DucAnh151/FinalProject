<template>
  <div class="bell-wrap" @click.stop>
    <button class="bell-btn" type="button" :aria-label="ui.t.notify.title" @click="toggle">
      🔔
      <span v-if="unread > 0" class="bell-badge">{{ unread > 99 ? '99+' : unread }}</span>
    </button>

    <div v-if="open" class="bell-panel">
      <div class="bell-head">
        <strong>{{ ui.t.notify.title }}</strong>
        <button v-if="unread > 0" type="button" class="link-btn" @click="readAll">{{ ui.t.notify.markAll }}</button>
      </div>

      <div v-if="loading && !items.length" class="bell-empty">{{ ui.t.notify.loading }}</div>
      <div v-else-if="!items.length" class="bell-empty">{{ ui.t.notify.empty }}</div>
      <ul v-else class="bell-list">
        <li v-for="n in items" :key="n.id" :class="['bell-item', { unread: !n.isRead }]" @click="readOne(n)">
          <div class="bell-item-title">{{ n.title || ui.t.notify.noTitle }}</div>
          <div class="bell-item-content">{{ n.content }}</div>
          <div class="bell-item-time">{{ formatTime(n.createdAt) }}</div>
        </li>
      </ul>

      <button v-if="hasMore" type="button" class="bell-more" :disabled="loading" @click="loadMore">
        {{ loading ? ui.t.notify.loading : ui.t.notify.loadMore }}
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as notificationApi from '@/domains/pam/notification'

// Chuông thông báo dùng chung cho header khách hàng và tài xế (PYC-01 §3.4).
// Polling số chưa đọc mỗi 30 giây; dọn timer khi component bị huỷ.
const POLL_MS = 30_000
const PAGE_SIZE = 10

const ui = useUiStore()
const open = ref(false)
const unread = ref(0)
const items = ref([])
const page = ref(0)
const total = ref(0)
const loading = ref(false)
let timer = null

const hasMore = computed(() => items.value.length < total.value)

async function refreshUnread() {
  try {
    const res = await notificationApi.getUnreadCount()
    unread.value = res.data.count
  } catch {
    // Lỗi mạng tạm thời: giữ số cũ, lần poll sau thử lại
  }
}

async function loadPage(target) {
  loading.value = true
  try {
    const res = await notificationApi.getNotifications({ page: target, size: PAGE_SIZE })
    items.value = target === 1 ? res.data.items : [...items.value, ...res.data.items]
    total.value = res.data.total
    page.value = target
  } catch {
    // Giữ danh sách đang có
  } finally {
    loading.value = false
  }
}

async function toggle() {
  open.value = !open.value
  if (open.value) {
    await Promise.all([loadPage(1), refreshUnread()])
  }
}

function loadMore() {
  loadPage(page.value + 1)
}

async function readOne(n) {
  if (n.isRead) return
  try {
    await notificationApi.markNotificationRead(n.id)
    items.value = items.value.map(x => (x.id === n.id ? { ...x, isRead: true } : x))
    unread.value = Math.max(0, unread.value - 1)
  } catch {
    // Không đánh dấu được: để nguyên trạng thái chưa đọc
  }
}

async function readAll() {
  try {
    await notificationApi.markAllNotificationsRead()
    items.value = items.value.map(x => ({ ...x, isRead: true }))
    unread.value = 0
  } catch {
    // Giữ nguyên
  }
}

function formatTime(value) {
  if (!value) return ''
  return new Date(value).toLocaleString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', {
    day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit',
    timeZone: 'Asia/Ho_Chi_Minh',
  })
}

function closePanel() { open.value = false }

onMounted(() => {
  refreshUnread()
  timer = setInterval(refreshUnread, POLL_MS)
  window.addEventListener('click', closePanel)
})

onUnmounted(() => {
  clearInterval(timer)
  window.removeEventListener('click', closePanel)
})
</script>

<style scoped>
.bell-wrap { position: relative; }
.bell-btn {
  position: relative;
  width: 32px;
  height: 32px;
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.95rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.bell-btn:hover { border-color: #e85d2f; }
.bell-badge {
  position: absolute;
  top: -6px;
  right: -6px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 8px;
  background: #e85d2f;
  color: #fff;
  font-size: 0.65rem;
  font-weight: 700;
  line-height: 16px;
  text-align: center;
}
.bell-panel {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 340px;
  max-height: 440px;
  overflow-y: auto;
  background: #1a1a1a;
  border: 1px solid #333;
  border-radius: 8px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.5);
  color: #ccc;
  z-index: 160;
}
.bell-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0.7rem 1rem;
  border-bottom: 1px solid #2d2d2d;
  font-size: 0.85rem;
  color: #fff;
}
.link-btn {
  background: none;
  border: none;
  color: #e85d2f;
  cursor: pointer;
  font-size: 0.75rem;
}
.bell-empty { padding: 1.25rem 1rem; font-size: 0.82rem; text-align: center; color: #888; }
.bell-list { list-style: none; margin: 0; padding: 0; }
.bell-item {
  padding: 0.7rem 1rem;
  border-bottom: 1px solid #2d2d2d;
  cursor: pointer;
  font-size: 0.8rem;
}
.bell-item:hover { background: rgba(255, 255, 255, 0.06); }
.bell-item.unread { background: rgba(232, 93, 47, 0.1); }
.bell-item-title { color: #fff; font-weight: 600; margin-bottom: 0.2rem; }
.bell-item-content { white-space: pre-line; word-break: break-word; }
.bell-item-time { margin-top: 0.3rem; font-size: 0.7rem; color: #888; }
.bell-more {
  width: 100%;
  padding: 0.6rem;
  background: none;
  border: none;
  color: #e85d2f;
  cursor: pointer;
  font-size: 0.8rem;
}
</style>
