<template>
  <section class="hero-section">
    <div class="hero-bg" aria-hidden="true"></div>
    <div class="hero-inner">
      <div class="hero-copy reveal">
        <p class="eyebrow">{{ t.eyebrow }}</p>
        <h1>{{ t.heroTitle }}</h1>
        <p class="hero-sub">{{ t.heroSub }}</p>
      </div>

      <form class="search-panel reveal" @submit.prevent="doSearch">
        <div class="field">
          <label>{{ t.origin }}</label>
          <select v-model="form.originId">
            <option value="">{{ t.chooseOrigin }}</option>
            <option v-for="p in provinces" :key="p.id" :value="p.id">{{ p.name }}</option>
          </select>
        </div>

        <div class="field">
          <label>{{ t.destination }}</label>
          <select v-model="form.destinationId">
            <option value="">{{ t.chooseDestination }}</option>
            <option v-for="p in provinces" :key="p.id" :value="p.id">{{ p.name }}</option>
          </select>
        </div>

        <div class="field">
          <label>{{ t.date }}</label>
          <input v-model="form.departureDate" type="date" :min="today" />
        </div>

        <button class="search-btn" type="submit" :disabled="loading">
          {{ loading ? t.searching : t.search }}
        </button>
      </form>

      <p v-if="error" class="form-error">{{ error }}</p>
    </div>
  </section>

  <section class="trust-section reveal" aria-label="Trust signals">
    <div v-for="item in trustCards" :key="item.label" class="trust-item">
      <span class="trust-icon">{{ item.icon }}</span>
      <strong>{{ formatMetric(item) }}</strong>
      <span>{{ item.label }}</span>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as tripApi from '@/domains/pam/trip'
import { useBookingStore } from '@/store/modules/booking'

// Hero: form tìm chuyến + dải số liệu (trust). Section "Tuyến phổ biến" gọi searchRoute() để điền sẵn form.
const props = defineProps({
  provinces: { type: Array, default: () => [] },
  stats:     { type: Object, default: null },    // null = chưa có số liệu thật → ẩn các thẻ số liệu
  ready:     { type: Boolean, default: false },   // dữ liệu landing đã tải xong → chạy hiệu ứng đếm số
})

const router = useRouter()
const auth = useAuthStore()
const ui = useUiStore()
const t = computed(() => ui.t.landing)

const displayed = ref({ trips: 0, operators: 0, customers: 0, rating: 0 })
const loading = ref(false)
const error = ref('')
const today = new Date().toISOString().split('T')[0]

const form = ref({
  originId: '',
  destinationId: '',
  departureDate: today,
})

// Chỉ hiện số liệu thật từ backend (không dùng số mặc định giả); thiếu thì ẩn thẻ
const trustCards = computed(() => {
  const st = props.stats
  const cards = []
  if (st?.trips > 0)     cards.push({ key: 'trips',     icon: '⌁', label: t.value.trustTrips,     suffix: '+' })
  if (st?.operators > 0) cards.push({ key: 'operators', icon: '◇', label: t.value.trustOperators, suffix: '+' })
  if (st?.rating > 0)    cards.push({ key: 'rating',    icon: '★', label: t.value.trustRating,    suffix: '★', decimal: true })
  cards.push({ key: 'support', icon: '☎', label: t.value.trustSupport, value: 24, suffix: '/7' })
  return cards
})

watch(() => props.ready, (isReady) => { if (isReady) animateStats() }, { immediate: true })

async function doSearch() {
  error.value = ''
  if (!form.value.originId || !form.value.destinationId || !form.value.departureDate) {
    error.value = t.value.missing
    return
  }
  if (form.value.originId === form.value.destinationId) {
    error.value = t.value.sameProvince
    return
  }

  loading.value = true
  try {
    const res = await tripApi.searchTrips({ params: form.value })
    useBookingStore().setSearch({ form: { ...form.value }, results: res.data })

    if (!auth.isLoggedIn) {
      sessionStorage.setItem('pam_login_notice', t.value.loginFirst)
      router.push({ path: '/login', query: { redirect: '/search' } })
      return
    }

    router.push('/search')
  } catch (e) {
    error.value = e.response?.data?.error || t.value.searchFailed
  } finally {
    loading.value = false
  }
}

function searchRoute(route) {
  if (route.originId && route.destinationId) {
    form.value.originId = route.originId
    form.value.destinationId = route.destinationId
  }
  doSearch()
}

function animateStats() {
  const duration = 900
  const startedAt = performance.now()
  const targets = {
    trips:     props.stats?.trips || 0,
    operators: props.stats?.operators || 0,
    customers: props.stats?.customers || 0,
    rating:    props.stats?.rating || 0,
  }

  function tick(now) {
    const progress = Math.min((now - startedAt) / duration, 1)
    displayed.value = {
      trips:     Math.round(targets.trips * progress),
      operators: Math.round(targets.operators * progress),
      customers: Math.round(targets.customers * progress),
      rating:    Number((targets.rating * progress).toFixed(1)),
    }
    if (progress < 1) requestAnimationFrame(tick)
  }

  requestAnimationFrame(tick)
}

function formatMetric(item) {
  if (item.decimal) return `${displayed.value.rating.toFixed(1)}${item.suffix}`
  const value = item.key === 'support' ? item.value : displayed.value[item.key]
  return `${Number(value).toLocaleString('vi-VN')}${item.suffix}`
}

defineExpose({ searchRoute })
</script>
