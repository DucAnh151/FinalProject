<template>
  <div class="cp-page">
    <UserHeader />
    <div class="cp-content">
      <RouterLink to="/my-tickets" class="cp-back">{{ t.toTickets }}</RouterLink>
      <div class="cp-title">{{ t.myTitle }}</div>
      <div class="cp-sub">{{ t.mySub }}</div>

      <div v-if="error" class="cp-alert">{{ error }}</div>
      <div v-if="loading" class="cp-empty">{{ t.loading }}</div>
      <div v-else-if="!items.length" class="cp-empty">{{ t.empty }}</div>

      <div v-for="c in items" :key="c.id" class="cp-card">
        <div class="cp-card-head">
          <strong>#{{ c.id }} · {{ ui.t.complaint.booking }} #{{ c.bookingId }}</strong>
          <span :class="['cp-badge', 'cp-' + c.status.toLowerCase()]">{{ t.status[c.status] || c.status }}</span>
        </div>
        <div class="cp-route">{{ c.route }}</div>
        <div class="cp-type">{{ t.types[c.type] || c.type }}</div>
        <div class="cp-reason">{{ c.reason }}</div>
        <div v-if="c.status === 'APPROVED'" class="cp-refund">{{ t.refunded }}: {{ money(c.refundAmount) }}</div>
        <div v-if="c.adminNote" class="cp-note"><strong>{{ t.adminNote }}:</strong> {{ c.adminNote }}</div>
        <div class="cp-time">
          {{ t.createdAt }}: {{ fmt(c.createdAt) }}<span v-if="c.handledAt"> · {{ t.handledAt }}: {{ fmt(c.handledAt) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import UserHeader from '@/components/GlobalHeader/UserHeader.vue'
import { useUiStore } from '@/store/modules/ui'
import * as complaintApi from '@/domains/pam/complaint'

// BR-20: khiếu nại của chính mình và kết quả xử lý
const ui = useUiStore()
const t = computed(() => ui.t.complaint)

const items = ref([])
const loading = ref(true)
const error = ref('')

const money = (v) => (v == null ? '—' : Number(v).toLocaleString('vi-VN') + 'đ')
const fmt = (iso) => (iso ? new Date(iso).toLocaleString(ui.locale === 'vi' ? 'vi-VN' : 'en-US', { timeZone: 'Asia/Ho_Chi_Minh' }) : '')

onMounted(async () => {
  try {
    const res = await complaintApi.getMyComplaints()
    items.value = res.data
  } catch (e) {
    error.value = e.response?.data?.error || t.value.loadFailed
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.cp-page { min-height: 100vh; background: var(--page-bg); color: var(--text); }
.cp-content { max-width: 760px; margin: 0 auto; padding: 1.5rem 1rem 3rem; }
.cp-back { font-size: 0.85rem; color: var(--accent); text-decoration: none; }
.cp-title { font-weight: 800; font-size: 1.3rem; margin-top: 0.6rem; }
.cp-sub { color: var(--muted); font-size: 0.85rem; margin-bottom: 1.25rem; }
.cp-empty { text-align: center; padding: 2rem; color: var(--muted); }
.cp-alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; margin-bottom: 1rem; background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
.cp-card { background: var(--panel); border: 1.5px solid var(--line); border-radius: 10px; padding: 1rem 1.15rem; margin-bottom: 0.9rem; display: flex; flex-direction: column; gap: 0.35rem; }
.cp-card-head { display: flex; justify-content: space-between; align-items: center; gap: 0.5rem; }
.cp-route { font-weight: 600; }
.cp-type { font-size: 0.8rem; color: var(--muted); }
.cp-reason { white-space: pre-line; font-size: 0.9rem; }
.cp-refund { color: #2d7a4f; font-weight: 700; }
.cp-note { font-size: 0.85rem; background: var(--input-bg); border-radius: 6px; padding: 0.5rem 0.7rem; white-space: pre-line; }
.cp-time { font-size: 0.75rem; color: var(--muted); }
.cp-badge { padding: 0.15rem 0.6rem; border-radius: 10px; font-size: 0.72rem; font-weight: 700; }
.cp-pending { background: rgba(230, 160, 30, 0.18); color: #b97a0a; }
.cp-approved { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.cp-rejected { background: rgba(192, 57, 43, 0.12); color: #c0392b; }
</style>
