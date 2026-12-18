<template>
  <aside class="sidebar" :class="{ collapsed }">
    <button class="collapse-btn" type="button"
      :title="collapsed ? ui.t.nav.expandMenu : ui.t.nav.collapseMenu"
      :aria-label="collapsed ? ui.t.nav.expandMenu : ui.t.nav.collapseMenu"
      @click="toggle">{{ collapsed ? '»' : '«' }}</button>
    <nav class="side-nav">
      <button v-for="tab in tabs" :key="tab.key"
        :class="['side-link', { active: tab.key === active }]"
        :title="tab.label"
        @click="emit('select', tab.key)">
        <span class="side-icon">{{ tab.icon }}</span>
        <span v-if="!collapsed" class="side-label">{{ tab.label }}</span>
      </button>
    </nav>
  </aside>
</template>

<script setup>
import { ref } from 'vue'
import { useUiStore } from '@/store/modules/ui'

// Menu dọc dùng chung cho khu quản trị và khu tài xế. Logo đặt ở thanh trên của từng trang
// nên không thu gọn theo menu. Trạng thái thu gọn nhớ riêng từng trang qua storageKey.
const props = defineProps({
  tabs:       { type: Array,  required: true },   // [{ key, icon, label }]
  active:     { type: String, required: true },
  storageKey: { type: String, default: 'pam_nav_collapsed' },
})
const emit = defineEmits(['select'])

const ui = useUiStore()
const collapsed = ref(localStorage.getItem(props.storageKey) === '1')

function toggle() {
  collapsed.value = !collapsed.value
  localStorage.setItem(props.storageKey, collapsed.value ? '1' : '0')
}
</script>

<style scoped>
.sidebar {
  width: 180px; flex-shrink: 0;
  background: #0d0d0d;
  position: sticky; top: 60px; z-index: 80;
  height: calc(100vh - 60px);
  display: flex; flex-direction: column;
  transition: width 0.18s ease;
}
.sidebar.collapsed { width: 54px; }
.collapse-btn {
  background: transparent; border: 1px solid rgba(255,255,255,0.2); color: #ccc;
  width: 26px; height: 26px; margin: 0.5rem 0.5rem 0; align-self: flex-end;
  border-radius: 6px; cursor: pointer; font-size: 0.85rem; font-weight: 700;
  display: inline-flex; align-items: center; justify-content: center;
  transition: all 0.15s; font-family: inherit;
}
.sidebar.collapsed .collapse-btn { align-self: center; margin: 0.5rem 0 0; }
.collapse-btn:hover { border-color: var(--accent); color: var(--accent); }
.side-nav { display: flex; flex-direction: column; gap: 2px; padding: 0.4rem 0.4rem 1rem; overflow-y: auto; }
.side-link {
  display: flex; align-items: center; gap: 0.5rem;
  background: none; border: none; color: #aaa;
  font-size: 0.8rem; font-weight: 500; text-align: left; line-height: 1.2;
  padding: 0.45rem 0.55rem; border-radius: 6px;
  cursor: pointer; transition: all 0.15s; font-family: inherit;
}
.sidebar.collapsed .side-link { justify-content: center; padding: 0.45rem 0; }
.side-icon { font-size: 0.95rem; line-height: 1; flex-shrink: 0; }
.side-label { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.side-link:hover { color: #fff; background: rgba(255,255,255,0.08); }
.side-link.active { color: #e85d2f; background: rgba(232,93,47,0.12); }
</style>
