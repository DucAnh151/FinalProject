<template>
  <div class="driver-page">
    <!-- NAV -->
    <nav class="navbar">
      <RouterLink to="/" class="nav-logo">PAM TRAVEL</RouterLink>
      <div class="nav-links">
        <button :class="['tab-btn', { active: mainView === 'trips' }]" @click="mainView = 'trips'">
          🚌 {{ ui.t.driver.myTrips }}
        </button>
        <button :class="['tab-btn', { active: mainView === 'scanner' }]" @click="mainView = 'scanner'">
          📷 {{ ui.t.driver.scanner }}
        </button>
      </div>
      <div class="nav-user-wrap">
        <!-- Theme toggle -->
        <button class="icon-btn" type="button" :aria-label="ui.t.header.theme" @click="ui.toggleDark()">
          {{ ui.isDark ? '☀' : '◐' }}
        </button>
        <!-- Language toggle -->
        <button class="text-btn" type="button" @click="ui.toggleLocale()">
          {{ ui.locale === 'vi' ? 'EN' : 'VI' }}
        </button>

        <NotificationBell />

        <div class="nav-user" style="position:relative">
          <div class="user-trigger-driver" @click.stop="showDriverDropdown = !showDriverDropdown">
            <span class="role-badge">DRIVER</span>
            <span class="username">{{ auth.user?.fullName }} </span>
            <img :src="driverAvatarSrc" class="nav-avatar-small" :alt="auth.user?.fullName" />▼
          </div>
          <div v-if="showDriverDropdown" class="dropdown-menu-dark">
            <RouterLink to="/settings" class="dropdown-item-dark">⚙ {{ ui.t.nav.settings }}</RouterLink>
            <button class="dropdown-item-dark btn-logout-item" @click="logout">🚪 {{ ui.t.nav.logout }}</button>
          </div>
        </div>
      </div>
    </nav>

    <!-- VIEW 1: CHUYẾN CỦA TÔI / VIEW 2: SOÁT VÉ — giữ mounted, chỉ ẩn/hiện để không mất lịch sử soát vé -->
    <DriverTripList v-show="mainView === 'trips'" @manifest="trip => manifestTrip = trip" @scan="goToScanner" />
    <TicketScanner v-show="mainView === 'scanner'" :active="mainView === 'scanner'" :trip="scannerTrip" @clear-trip="scannerTrip = null" />

    <!-- MODAL: MANIFEST HÀNH KHÁCH -->
    <ManifestModal v-if="manifestTrip" :trip="manifestTrip" @close="manifestTrip = null" />
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import NotificationBell from '@/components/NotificationBell/NotificationBell.vue'
import DriverTripList from './components/DriverTripList.vue'
import TicketScanner from './components/TicketScanner.vue'
import ManifestModal from './components/ManifestModal.vue'
import { resolveImageUrl } from '@/utils/imageUrl'
import './components/driverShared.css'

const router = useRouter()
const auth   = useAuthStore()
const ui     = useUiStore()
const showDriverDropdown = ref(false)

const driverAvatarSrc = computed(() => {
  if (auth.user?.avatarUrl) return resolveImageUrl(auth.user.avatarUrl)
  const initial = (auth.user?.fullName || 'D')[0].toUpperCase()
  return `data:image/svg+xml;utf8,<svg xmlns="http://www.w3.org/2000/svg" width="28" height="28"><rect width="28" height="28" rx="6" fill="%23e85d2f"/><text x="50%" y="56%" text-anchor="middle" font-family="Arial" font-size="14" font-weight="bold" fill="white">${initial}</text></svg>`
})

// ── Views ──
const mainView     = ref('trips')
const scannerTrip  = ref(null)   // chuyến đang soát vé
const manifestTrip = ref(null)   // chuyến đang xem danh sách hành khách

function goToScanner(trip) {
  scannerTrip.value = trip
  mainView.value = 'scanner'
}

async function logout() { await auth.logout(); router.push('/login') }
</script>

<style scoped>
.driver-page { min-height: 100vh; background: var(--page-bg); color: var(--text); font-family: 'DM Sans', sans-serif; }
.navbar {
  background: #0d0d0d;
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 2.5rem; height: 60px;
  position: sticky; top: 0; z-index: 100;
}
.nav-logo { font-family: 'Bebas Neue', sans-serif; font-size: 1.8rem; color: #e85d2f; letter-spacing: 2px; text-decoration: none; }
.nav-links { display: flex; gap: 0.25rem; }
.tab-btn {
  background: none; border: none; color: #aaa;
  font-size: 0.85rem; font-weight: 500;
  padding: 0.4rem 0.9rem; border-radius: 4px;
  cursor: pointer; transition: all 0.15s; font-family: inherit;
}
.tab-btn:hover { color: #fff; background: rgba(255,255,255,0.08); }
.tab-btn.active { color: #e85d2f; background: rgba(232,93,47,0.1); }
.nav-user-wrap { display: flex; align-items: center; gap: 1rem; }
.nav-user { display: flex; align-items: center; gap: 0.75rem; font-size: 0.82rem; color: #ccc; }
.role-badge { font-size: 0.7rem; font-weight: 600; padding: 0.2rem 0.6rem; border-radius: 10px; background: rgba(240,165,0,0.2); color: #f0a500; }
.btn-logout { background: none; border: 1px solid #444; color: #888; padding: 0.25rem 0.7rem; border-radius: 4px; cursor: pointer; font-size: 0.78rem; transition: all 0.15s; }
.btn-logout:hover { border-color: #e85d2f; color: #e85d2f; }
.icon-btn,
.text-btn {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: #ccc;
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.85rem;
  font-weight: 700;
  transition: all 0.15s;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.icon-btn {
  width: 32px;
  height: 32px;
}
.text-btn {
  padding: 4px 8px;
  height: 32px;
}
.icon-btn:hover,
.text-btn:hover {
  border-color: var(--accent);
  color: var(--accent);
}
.user-trigger-driver {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  padding: 0.35rem 0.75rem;
  border-radius: 6px;
  transition: background 0.15s;
}
.user-trigger-driver:hover {
  background: rgba(255,255,255,0.08);
}
.user-trigger-driver {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  cursor: pointer;
  padding: 0.35rem 0.75rem;
  border-radius: 6px;
  transition: background 0.15s;
}
.user-trigger-driver:hover {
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
