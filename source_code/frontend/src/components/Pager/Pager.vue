<template>
  <div v-if="total > 0" class="pager">
    <span class="pager-info">{{ from }}–{{ to }} / {{ total }}</span>
    <div class="pager-btns">
      <button type="button" class="pager-btn" :disabled="page <= 1" @click="go(1)">«</button>
      <button type="button" class="pager-btn" :disabled="page <= 1" @click="go(page - 1)">‹</button>
      <span class="pager-page">{{ page }} / {{ pageCount }}</span>
      <button type="button" class="pager-btn" :disabled="page >= pageCount" @click="go(page + 1)">›</button>
      <button type="button" class="pager-btn" :disabled="page >= pageCount" @click="go(pageCount)">»</button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

// Phân trang dùng chung cho danh sách admin / thông báo. page đếm từ 1 (khớp API backend).
const props = defineProps({
  page:  { type: Number, required: true },
  size:  { type: Number, default: 20 },
  total: { type: Number, default: 0 },
})
const emit = defineEmits(['update:page'])

const pageCount = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const from = computed(() => (props.total === 0 ? 0 : (props.page - 1) * props.size + 1))
const to = computed(() => Math.min(props.page * props.size, props.total))

function go(target) {
  const next = Math.min(Math.max(1, target), pageCount.value)
  if (next !== props.page) emit('update:page', next)
}
</script>

<style scoped>
.pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.75rem 0.25rem;
  font-size: 0.8rem;
  color: var(--muted);
}
.pager-btns { display: flex; align-items: center; gap: 0.35rem; }
.pager-btn {
  min-width: 32px;
  height: 30px;
  border: 1px solid var(--line);
  background: var(--panel);
  color: var(--text);
  border-radius: 6px;
  cursor: pointer;
  font-size: 0.9rem;
}
.pager-btn:hover:not(:disabled) { border-color: var(--accent); color: var(--accent); }
.pager-btn:disabled { opacity: 0.4; cursor: not-allowed; }
.pager-page { padding: 0 0.5rem; color: var(--text); font-weight: 600; }
</style>
