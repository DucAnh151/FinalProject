<template>
  <div class="pol-page" :class="{ dark: ui.isDark }">
    <UserHeader v-if="auth.isLoggedIn" />
    <PublicHeader
      v-else
      :dark="ui.isDark"
      :locale="ui.locale"
      @toggle-theme="ui.toggleDark()"
      @toggle-locale="ui.toggleLocale()"
    />

    <main class="pol-main">
      <h1>{{ t.title }}</h1>
      <p class="pol-sub">{{ t.sub }}</p>

      <div v-if="error" class="pol-alert">{{ error }}</div>
      <div v-else-if="loading" class="pol-empty">{{ t.loading }}</div>
      <div v-else-if="!items.length" class="pol-empty">{{ t.empty }}</div>

      <template v-else>
        <div class="pol-tabs" role="tablist">
          <button v-for="p in items" :key="p.slug" type="button" role="tab"
            :class="['pol-tab', { active: p.slug === current }]" @click="select(p.slug)">{{ p.title }}</button>
        </div>
        <article v-if="currentItem" class="pol-card">
          <h2>{{ currentItem.title }}</h2>
          <!-- Văn bản thuần: giữ xuống dòng bằng CSS, không render HTML -->
          <div class="pol-content">{{ currentItem.content }}</div>
          <div class="pol-updated">{{ t.updatedAt }}: {{ fmt(currentItem.updatedAt) }}</div>
        </article>
      </template>
    </main>

    <PublicFooter :dark="ui.isDark" :locale="ui.locale" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PublicFooter from '@/components/GlobalFooter/PublicFooter.vue'
import PublicHeader from '@/components/GlobalHeader/PublicHeader.vue'
import UserHeader from '@/components/GlobalHeader/UserHeader.vue'
import { useAuthStore } from '@/store/modules/auth'
import { useUiStore } from '@/store/modules/ui'
import * as policyApi from '@/domains/pam/policy'

// Trang Quy định (công khai): quy chế, hoàn tiền, khiếu nại. Chọn mục qua ?muc=<slug>
const auth = useAuthStore()
const ui = useUiStore()
const route = useRoute()
const router = useRouter()
const t = computed(() => ui.t.policyPage)

const items = ref([])
const current = ref('')
const loading = ref(true)
const error = ref('')

const currentItem = computed(() => items.value.find(p => p.slug === current.value))
const fmt = (iso) => (iso ? new Date(iso).toLocaleDateString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', { timeZone: 'Asia/Ho_Chi_Minh' }) : '')

function select(slug) {
  current.value = slug
  router.replace({ query: { muc: slug } })
}

onMounted(async () => {
  try {
    const res = await policyApi.getPolicies()
    items.value = res.data
    const wanted = String(route.query.muc || '')
    current.value = items.value.some(p => p.slug === wanted) ? wanted : (items.value[0]?.slug || '')
  } catch (e) {
    error.value = e.response?.data?.error || t.value.loadFailed
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.pol-page { min-height: 100vh; display: flex; flex-direction: column; background: var(--page-bg); color: var(--text); }
.pol-main { flex: 1; width: min(860px, 100%); margin: 0 auto; padding: 2rem 1rem 3rem; }
h1 { margin: 0; font-size: 1.6rem; }
.pol-sub { color: var(--muted); margin: 0.3rem 0 1.5rem; }
.pol-empty { text-align: center; padding: 2rem; color: var(--muted); }
.pol-alert { padding: 0.65rem 0.9rem; border-radius: 8px; background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
.pol-tabs { display: flex; flex-wrap: wrap; gap: 0.5rem; margin-bottom: 1rem; }
.pol-tab {
  border: 1.5px solid var(--line); background: var(--panel); color: var(--text); border-radius: 20px;
  padding: 0.4rem 1rem; cursor: pointer; font-family: inherit; font-size: 0.85rem;
}
.pol-tab.active { background: var(--accent); border-color: var(--accent); color: #fff; }
.pol-card { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.5rem; }
.pol-card h2 { margin: 0 0 1rem; font-size: 1.15rem; }
.pol-content { white-space: pre-line; line-height: 1.7; font-size: 0.95rem; }
.pol-updated { margin-top: 1.25rem; font-size: 0.75rem; color: var(--muted); }
</style>
