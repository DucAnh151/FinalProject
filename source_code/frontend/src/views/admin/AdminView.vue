<template>
  <div class="admin-page">
    <!-- THANH TRÊN: logo về trang chủ (luôn đầy đủ, không thu gọn) + giao diện, ngôn ngữ, tài khoản -->
    <header class="topbar">
      <RouterLink to="/" class="nav-logo" title="PAM TRAVEL">PAM TRAVEL</RouterLink>
      <div class="topbar-right">
        <button class="icon-btn" type="button" :aria-label="ui.t.header.theme" @click="ui.toggleDark()">
          {{ ui.isDark ? '☀' : '◐' }}
        </button>
        <button class="text-btn" type="button" @click="ui.toggleLocale()">
          {{ ui.locale === 'vi' ? 'EN' : 'VI' }}
        </button>
        <div class="nav-user" style="position:relative">
          <div class="user-trigger-admin" @click.stop="showAdminDropdown = !showAdminDropdown">
            <span class="role-badge">ADMIN</span>
            <span class="username">{{ auth.user?.fullName }} </span>
            <img :src="adminAvatarSrc" class="nav-avatar-small" :alt="auth.user?.fullName" />▼
          </div>
          <div v-if="showAdminDropdown" class="dropdown-menu-dark">
            <RouterLink to="/settings" class="dropdown-item-dark">⚙ {{ ui.t.nav.settings }}</RouterLink>
            <button class="dropdown-item-dark btn-logout-item" @click="logout">🚪 {{ ui.t.nav.logout }}</button>
          </div>
        </div>
      </div>
    </header>

    <div class="admin-body">
      <SideNav :tabs="tabs" :active="activeTab" storage-key="pam_admin_nav_collapsed" @select="switchTab" />

      <div class="admin-main">
        <!-- STATS ROW -->
        <div class="stats-row">
          <div class="stat-card" v-for="s in summaryCards" :key="s.label">
            <div class="stat-num">{{ s.value }}</div>
            <div class="stat-label">{{ s.label }}</div>
          </div>
        </div>

        <!-- TABS CONTENT: mỗi tab là component riêng ở views/admin/tabs/ -->
        <div class="content">
          <!-- 6 tab dưới chỉ mount khi mở lần đầu (tải dữ liệu lúc đó), sau đó giữ mounted + v-show để giữ state -->
          <OperatorsTab v-if="opened.has('operators')" v-show="activeTab === 'operators'" :sync="tripSync"
            @trips-changed="onTripsChanged" />
          <TripsTab v-if="opened.has('trips')" v-show="activeTab === 'trips'" :drivers="drivers" :sync="tripSync"
            @trips-changed="onTripsChanged" />
          <BookingsTab v-if="opened.has('bookings')" v-show="activeTab === 'bookings'" />
          <UsersTab v-if="opened.has('users')" v-show="activeTab === 'users'" />
          <PaymentsTab v-if="opened.has('payments')" v-show="activeTab === 'payments'" />
          <StatsTab v-if="opened.has('stats')" v-show="activeTab === 'stats'" :active="activeTab === 'stats'" />

          <ScheduleTab v-if="activeTab === 'schedules'" :drivers="drivers" />
          <NotificationTab v-if="activeTab === 'notifications'" />
          <ComplaintTab v-if="activeTab === 'complaints'" />
          <PolicyTab v-if="activeTab === 'policies'" />
        </div><!-- /content -->
      </div><!-- /admin-main -->
    </div><!-- /admin-body -->
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import SideNav from '@/components/SideNav/SideNav.vue'
import OperatorsTab from './tabs/OperatorsTab.vue'
import TripsTab from './tabs/TripsTab.vue'
import BookingsTab from './tabs/BookingsTab.vue'
import UsersTab from './tabs/UsersTab.vue'
import PaymentsTab from './tabs/PaymentsTab.vue'
import StatsTab from './tabs/StatsTab.vue'
import ScheduleTab from './tabs/ScheduleTab.vue'
import NotificationTab from './tabs/NotificationTab.vue'
import ComplaintTab from './tabs/ComplaintTab.vue'
import PolicyTab from './tabs/PolicyTab.vue'
import { resolveImageUrl } from '@/utils/imageUrl'

const router = useRouter()
const auth   = useAuthStore()
const ui     = useUiStore()
const { formatPrice } = useFormat()
const showAdminDropdown = ref(false)
const adminAvatarSrc = computed(() => {
  if (auth.user?.avatarUrl) return resolveImageUrl(auth.user.avatarUrl)
  const initial = (auth.user?.fullName || 'A')[0].toUpperCase()
  return `data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28"><rect width="28" height="28" rx="6" fill="%23e85d2f"/><text x="50%" y="56%" text-anchor="middle" font-family="Arial" font-size="14" font-weight="bold" fill="white">${initial}</text></svg>`
})

function closeAdminDropdown() { showAdminDropdown.value = false }

// ── Tabs ──
const activeTab = ref('operators')
const opened = reactive(new Set(['operators']))  // tab đã mở ít nhất 1 lần → đã mount
// Icon tách khỏi locales để menu thu gọn chỉ hiện icon; thứ tự key = thứ tự hiển thị
const TAB_ICONS = {
  operators: '🏢', trips: '🚌', bookings: '🎫', users: '👤', payments: '💳',
  schedules: '🗓', notifications: '🔔', complaints: '📨', policies: '📜', stats: '📊',
}
const tabs = computed(() => Object.entries(TAB_ICONS).map(([key, icon]) => ({
  key,
  icon,
  label: ui.t.admin.tabs[key],
})))

// ── Dữ liệu dùng chung giữa tab ──
const drivers = ref([])  // dropdown gán tài xế (tab Chuyến xe, Lịch chạy)

// Số liệu thẻ tổng quan — lấy từ GET /admin/overview, không phụ thuộc tab nào đã mở
const overview = reactive({ operatorCount: 0, tripCount: 0, bookingCount: 0, revenue: 0 })
const summaryCards = computed(() => [
  { label: `${TAB_ICONS.operators} ${ui.t.admin.tabs.operators}`, value: overview.operatorCount },
  { label: `${TAB_ICONS.trips} ${ui.t.admin.tabs.trips}`,         value: overview.tripCount },
  { label: `${TAB_ICONS.bookings} ${ui.t.admin.tabs.bookings}`,   value: overview.bookingCount },
  { label: ui.t.admin.revenue,                                    value: formatPrice(overview.revenue || 0) },
])

async function loadOverview() {
  try {
    const res = await adminApi.getOverview()
    Object.assign(overview, res.data)
  } catch {
    // giữ số liệu cũ; lỗi hiển thị ở từng tab khi mở
  }
}

// Tab Nhà xe và Chuyến xe cùng đụng dữ liệu chuyến → báo nhau tải lại (source = tab phát ra)
const tripSync = reactive({ key: 0, source: '' })
function onTripsChanged(source) {
  tripSync.source = source
  tripSync.key++
  loadOverview()
}

onMounted(() => {
  loadOverview()
  loadDrivers()
  window.addEventListener('click', closeAdminDropdown)
})
onUnmounted(() => window.removeEventListener('click', closeAdminDropdown))

function switchTab(key) {
  opened.add(key)
  activeTab.value = key
}

async function loadDrivers() {
  try {
    const res = await adminApi.getUsers({ role: 'DRIVER', size: 100 })
    drivers.value = res.data.items
  } catch { drivers.value = [] }
}

async function logout() { await auth.logout(); router.push('/login') }
</script>

<style scoped>
.admin-page { display: flex; flex-direction: column; min-height: 100vh; background: var(--page-bg); color: var(--text); font-family: 'DM Sans', sans-serif; }
.admin-body { display: flex; flex: 1; min-height: 0; }

.nav-logo {
  font-family: 'Bebas Neue', sans-serif; font-size: 1.8rem; color: #e85d2f;
  letter-spacing: 2px; text-decoration: none; white-space: nowrap;
}

/* Khu vực nội dung bên phải; min-width: 0 để bảng rộng không đẩy giãn layout */
.admin-main { flex: 1; min-width: 0; }
.topbar {
  background: #0d0d0d;
  display: flex; align-items: center; justify-content: space-between; gap: 1rem;
  padding: 0 2rem; height: 60px; flex-shrink: 0;
  position: sticky; top: 0; z-index: 100;
}
.topbar-right { display: flex; align-items: center; gap: 1rem; }
.nav-user { display: flex; align-items: center; gap: 0.75rem; font-size: 0.82rem; color: #ccc; }
.role-badge { font-size: 0.7rem; font-weight: 600; padding: 0.2rem 0.6rem; border-radius: 10px; background: rgba(255,255,255,0.08); color: #e85d2f; }
.btn-logout { background: none; border: 1px solid #444; color: #888; padding: 0.25rem 0.7rem; border-radius: 4px; cursor: pointer; font-size: 0.78rem; transition: all 0.15s; }
.btn-logout:hover { border-color: #e85d2f; color: #e85d2f; }
.icon-btn, .text-btn {
  background: transparent; border: 1px solid rgba(255,255,255,0.2); color: #ccc;
  border-radius: 6px; cursor: pointer; font-size: 0.85rem; font-weight: 700;
  transition: all 0.15s; display: inline-flex; align-items: center; justify-content: center;
}
.icon-btn { width: 32px; height: 32px; }
.text-btn { padding: 4px 8px; height: 32px; }
.icon-btn:hover, .text-btn:hover { border-color: var(--accent); color: var(--accent); }
.stats-row { display: grid; grid-template-columns: repeat(4, 1fr); gap: 1px; background: var(--line); border-bottom: 1px solid var(--line); }
.stat-card { background: var(--panel); padding: 1.25rem 1.5rem; display: flex; flex-direction: column; gap: 0.3rem; }
.stat-num { font-family: 'Bebas Neue', sans-serif; font-size: 2rem; color: var(--accent); line-height: 1; }
.stat-label { font-size: 0.75rem; color: var(--muted); font-weight: 500; text-transform: uppercase; letter-spacing: 0.5px; }
.content { padding: 1.5rem 2rem; }
.user-trigger-admin {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  padding: 0.35rem 0.75rem;
  border-radius: 6px;
  transition: background 0.15s;
}
.user-trigger-admin:hover {
  background: rgba(255,255,255,0.08);
}
.nav-avatar-small {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  object-fit: cover;
  border: 1.5px solid rgba(255,255,255,0.2);
  flex-shrink: 0;
}
.dropdown-menu-dark {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  background: #1a1a1a;
  border: 1px solid #333;
  border-radius: 8px;
  min-width: 170px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.5);
  display: flex;
  flex-direction: column;
  padding: 0.4rem 0;
  z-index: 150;
}
.dropdown-item-dark {
  color: #ccc;
  text-decoration: none;
  font-size: 0.82rem;
  padding: 0.6rem 1rem;
  text-align: left;
  background: none;
  border: none;
  width: 100%;
  cursor: pointer;
  transition: all 0.15s;
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-family: inherit;
}
.dropdown-item-dark:hover {
  background: rgba(255,255,255,0.08);
  color: #fff;
}
.btn-logout-item {
  border-top: 1px solid #2d2d2d;
  color: #e85d2f;
}
</style>
