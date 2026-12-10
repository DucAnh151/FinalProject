<template>
  <span :class="['status-badge', `badge-${status.toLowerCase()}`]">{{ label }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { useUiStore } from '@/store/modules/ui'

// Badge trạng thái vé (CONFIRMED / PENDING / CASH_PENDING / CANCELLED / COMPLETED) — dùng ở danh sách và modal chi tiết.
const props = defineProps({
  status: { type: String, required: true },
})

const ui = useUiStore()

const label = computed(() => ({
  CONFIRMED:    ui.t.tickets.statusConf,
  PENDING:      ui.t.tickets.statusPend,
  CASH_PENDING: ui.t.tickets.statusCash,
  CANCELLED:    ui.t.tickets.statusCanc,
  COMPLETED:    ui.t.tickets.statusComp,
}[props.status] || props.status))
</script>

<style scoped>
.status-badge {
  display: inline-block; padding: 0.15rem 0.6rem;
  border-radius: 20px; font-size: 0.68rem; font-weight: 600;
}
.badge-confirmed { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.badge-pending { background: rgba(240, 165, 0, 0.15); color: #f0a500; }
.badge-cash_pending { background: rgba(13, 110, 253, 0.15); color: #0d6efd; }
.badge-cancelled { background: rgba(192, 57, 43, 0.15); color: #c0392b; }
.badge-completed { background: var(--tag-bg); color: var(--muted); }
</style>
