<template>
  <div class="landing" :class="{ dark: darkMode }">
    <!-- Authenticated: UserHeader with nav/theme/user menu -->
    <UserHeader v-if="auth.isLoggedIn" />
    <!-- Guest: PublicHeader -->
    <PublicHeader
      v-else
      :dark="darkMode"
      :locale="locale"
      @toggle-theme="ui.toggleDark()"
      @toggle-locale="toggleLocale"
    />

    <main>
      <HeroSearch ref="hero" :provinces="provinces" :stats="stats" :ready="ready" />
      <ShowcaseSections :popular-routes="popularRoutes" :operators="operators" :banners="banners"
        @book-route="route => hero.searchRoute(route)" />
      <ReviewsSection :reviews="reviews" />
    </main>

    <PublicFooter :dark="darkMode" :locale="locale" />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, nextTick } from 'vue'
import PublicFooter from '@/components/GlobalFooter/PublicFooter.vue'
import PublicHeader from '@/components/GlobalHeader/PublicHeader.vue'
import UserHeader from '@/components/GlobalHeader/UserHeader.vue'
import HeroSearch from './components/HeroSearch.vue'
import ShowcaseSections from './components/ShowcaseSections.vue'
import ReviewsSection from './components/ReviewsSection.vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as landingApi from '@/domains/pam/landing'
import * as reviewApi from '@/domains/pam/review'
import * as tripApi from '@/domains/pam/trip'
import { useBookingStore } from '@/store/modules/booking'
import './components/landing.css'

const auth = useAuthStore()
const ui = useUiStore()

const locale = computed(() => ui.locale)
const darkMode = computed(() => ui.isDark)

const hero = ref(null)
const provinces = ref([])
const popularRoutes = ref([])
const operators = ref([])
const banners = ref([])
const reviews = ref([])
const stats = ref(null)   // null = không tải được số liệu thật → HeroSearch ẩn thẻ số liệu
const ready = ref(false)   // đã tải xong tỉnh + dữ liệu landing

onMounted(async () => {
  await Promise.all([loadProvinces(), loadLandingData()])
  setupReveal()
  ready.value = true
})

function toggleLocale() {
  ui.toggleLocale()
  nextTick(() => setupReveal())
}


async function loadProvinces() {
  try {
    const res = await tripApi.getProvinces()
    provinces.value = res.data
    useBookingStore().setProvinces(res.data)
  } catch {
    provinces.value = [
      { id: 1, name: 'Hà Nội' },
      { id: 2, name: 'Hồ Chí Minh' },
      { id: 3, name: 'Đà Nẵng' },
    ]
  }
}

async function loadLandingData() {
  // Mỗi phần tải độc lập: phần nào lỗi thì chỉ phần đó dùng fallback
  const [routesRes, operatorsRes, statsRes, bannersRes, reviewsRes] = await Promise.allSettled([
    landingApi.getPopularRoutes(),
    landingApi.getFeaturedOperators(),
    landingApi.getLandingStats(),
    landingApi.getBanners(),
    reviewApi.getRecentReviews({ params: { limit: 8 } }),
  ])
  popularRoutes.value = routesRes.status === 'fulfilled' ? routesRes.value.data : fallbackRoutes()
  operators.value     = operatorsRes.status === 'fulfilled' ? operatorsRes.value.data : fallbackOperators()
  banners.value       = bannersRes.status === 'fulfilled' ? bannersRes.value.data : fallbackBanners()
  stats.value         = statsRes.status === 'fulfilled' ? statsRes.value.data : null
  reviews.value       = reviewsRes.status === 'fulfilled' ? reviewsRes.value.data : []
}

let revealObserver = null

onUnmounted(() => revealObserver?.disconnect())

function setupReveal() {
  if (!revealObserver) {
    revealObserver = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) entry.target.classList.add('is-visible')
      })
    }, { threshold: 0.16 })
  }
  document.querySelectorAll('.reveal').forEach((el) => {
    if (!el.classList.contains('is-visible')) {
      revealObserver.observe(el)
    } else {
      el.classList.add('is-visible')
    }
  })
}

function fallbackRoutes() {
  return [
    { id: 1, originId: 1, destinationId: 3, origin: 'Hà Nội', destination: 'Đà Nẵng', basePrice: 350000, description: 'Hà Nội → Đà Nẵng, 16 giờ di chuyển', imageUrl: '/images/routes/ha-noi-da-nang.png' },
    { id: 2, originId: 3, destinationId: 2, origin: 'Đà Nẵng', destination: 'Hồ Chí Minh', basePrice: 180000, description: 'Đà Nẵng → Hồ Chí Minh, 8 giờ di chuyển', imageUrl: '/images/routes/da-nang-sai-gon.png' },
    { id: 3, originId: 1, destinationId: 2, origin: 'Hà Nội', destination: 'Hồ Chí Minh', basePrice: 500000, description: 'Hà Nội → Hồ Chí Minh, 24 giờ di chuyển', imageUrl: '/images/routes/ha-noi-sai-gon.png' },
  ]
}

function fallbackOperators() {
  return [
    { id: 1, name: 'Nhà xe Phương Trang', logoUrl: '/images/operators/phuong-trang.png', rating: null, description: 'Mạng lưới tuyến phủ rộng.' },
    { id: 2, name: 'Nhà xe Thành Bưởi', logoUrl: '/images/operators/thanh-buoi.png', rating: null, description: 'Nhiều khung giờ trọng điểm.' },
    { id: 3, name: 'Nhà xe Hoàng Long', logoUrl: '/images/operators/hoang-long.png', rating: null, description: 'Xe giường nằm đường dài.' },
  ]
}

function fallbackBanners() {
  return [
    { id: 1, title: 'Phương Trang — Ưu đãi 20%', imageUrl: '/images/banners/phuong-trang-offer.png' },
    { id: 2, title: 'Thành Bưởi — Giá tốt nhất', imageUrl: '/images/banners/thanh-buoi-offer.png' },
    { id: 3, title: 'Hoàng Long — Flash sale', imageUrl: '/images/banners/hoang-long-offer.png' },
  ]
}
</script>
