<template>
  <section id="routes" class="section">
    <div class="section-head reveal">
      <p>{{ t.routesEyebrow }}</p>
      <h2>{{ t.routesTitle }}</h2>
    </div>

    <div class="route-grid">
      <article v-for="route in popularRoutes" :key="route.id" class="route-card reveal">
        <img loading="lazy" :src="resolveImageUrl(route.imageUrl) || '/images/routes/ha-noi-da-nang.png'" :alt="route.description" />
        <div class="route-body">
          <h3>{{ route.origin }} → {{ route.destination }}</h3>
          <p>{{ route.description }}</p>
          <div class="route-meta">
            <span>{{ formatPrice(route.basePrice) }}đ</span>
            <button type="button" @click="emit('book-route', route)">{{ t.bookNow }}</button>
          </div>
        </div>
      </article>
    </div>
  </section>

  <section id="operators" class="section operator-band">
    <div class="section-head reveal">
      <p>{{ t.operatorsEyebrow }}</p>
      <h2>{{ t.operatorsTitle }}</h2>
    </div>

    <div class="operator-grid">
      <article v-for="operator in operators" :key="operator.id" class="operator-card reveal">
        <img loading="lazy" :src="resolveImageUrl(operator.logoUrl) || '/images/operators/phuong-trang.png'" :alt="operator.name" />
        <div>
          <h3>{{ operator.name }}</h3>
          <p>{{ operator.description || operator.hotline }}</p>
          <span>{{ operator.rating ? `${operator.rating}★` : t.noRating }}</span>
        </div>
      </article>
    </div>
  </section>

  <section id="steps" class="section">
    <div class="section-head reveal">
      <p>{{ t.stepsEyebrow }}</p>
      <h2>{{ t.stepsTitle }}</h2>
    </div>

    <div class="steps">
      <article v-for="step in steps" :key="step.icon" class="step reveal">
        <span>{{ step.icon }}</span>
        <h3>{{ step.title }}</h3>
        <p>{{ step.text }}</p>
      </article>
    </div>
  </section>

  <section id="offers" class="section offers-section">
    <div class="section-head reveal">
      <p>{{ t.offersEyebrow }}</p>
      <h2>{{ t.offersTitle }}</h2>
    </div>

    <div class="offer-grid">
      <article v-for="banner in banners" :key="banner.id" class="offer-card reveal">
        <img loading="lazy" :src="resolveImageUrl(banner.imageUrl) || '/images/banners/phuong-trang-offer.png'" :alt="banner.title" />
        <div>
          <h3>{{ banner.title }}</h3>
          <p>{{ t.offerSub }}</p>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import { resolveImageUrl } from '@/utils/imageUrl'

// Các section giới thiệu: tuyến phổ biến, nhà xe nổi bật, 3 bước đặt vé, ưu đãi.
defineProps({
  popularRoutes: { type: Array, default: () => [] },
  operators:     { type: Array, default: () => [] },
  banners:       { type: Array, default: () => [] },
})
const emit = defineEmits(['book-route'])

const ui = useUiStore()
const t = computed(() => ui.t.landing)
const steps = computed(() => t.value.steps || [])

function formatPrice(value) {
  return Number(value || 0).toLocaleString('vi-VN')
}
</script>
