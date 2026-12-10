<template>
  <!-- Khung modal dùng chung (admin): overlay + hộp + tiêu đề + nút đóng. Nội dung đặt trong slot. -->
  <Teleport to="body">
    <div class="modal-overlay" @click.self="emit('close')">
      <div class="modal-box" role="dialog" :style="maxWidth ? { maxWidth } : null">
        <div class="modal-header">
          <h2 class="modal-title">{{ title }}</h2>
          <button type="button" class="modal-close" @click="emit('close')">✕</button>
        </div>
        <div class="modal-slot">
          <slot />
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
defineProps({
  title:    { type: String, default: '' },
  maxWidth: { type: String, default: '' },
})
const emit = defineEmits(['close'])
</script>

<style scoped>
.modal-overlay {
  position: fixed; inset: 0; background: rgba(0,0,0,0.65);
  backdrop-filter: blur(4px); display: flex; align-items: center; justify-content: center;
  z-index: 1000; padding: 1rem; animation: fadeIn 0.15s ease;
}
@keyframes fadeIn { from { opacity:0 } to { opacity:1 } }

.modal-box {
  background: var(--panel, #1a1a1a); border: 1.5px solid var(--line, #2a2a2a);
  border-radius: 16px; width: 100%; max-width: 540px; max-height: 90vh;
  overflow-y: auto; box-shadow: 0 24px 80px rgba(0,0,0,0.5); animation: slideUp 0.2s ease;
}
@keyframes slideUp { from { transform: translateY(20px); opacity:0 } to { transform: none; opacity:1 } }

.modal-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 1.25rem 1.5rem 1rem; border-bottom: 1px solid var(--line);
}
.modal-title { font-family: 'Bebas Neue', sans-serif; font-size: 1.3rem; letter-spacing: 1px; color: var(--text); margin: 0; }
.modal-close {
  background: none; border: none; color: var(--muted); font-size: 1.1rem; cursor: pointer;
  width: 32px; height: 32px; display: flex; align-items: center; justify-content: center;
  border-radius: 6px; transition: all 0.15s;
}
.modal-close:hover { background: rgba(255,255,255,0.07); color: var(--text); }

/* Style form dùng chung cho nội dung slot (các modal thêm/sửa của admin) */
.modal-slot :deep(.modal-loading) { padding: 2rem; text-align: center; color: var(--muted); font-size: 0.85rem; }
.modal-slot :deep(.modal-form) { padding: 1.25rem 1.5rem 1.5rem; display: flex; flex-direction: column; gap: 1rem; }

.modal-slot :deep(.form-row)  { display: flex; flex-direction: column; gap: 0.35rem; }
.modal-slot :deep(.form-row-2) { display: grid; grid-template-columns: 1fr 1fr; gap: 0.75rem; }
.modal-slot :deep(.form-col)  { display: flex; flex-direction: column; gap: 0.35rem; }

.modal-slot :deep(.form-label) { font-size: 0.72rem; font-weight: 700; text-transform: uppercase; letter-spacing: 0.8px; color: var(--muted); }
.modal-slot :deep(.form-select),
.modal-slot :deep(.form-input) {
  background: var(--input-bg, #111); border: 1.5px solid var(--line);
  border-radius: 8px; color: var(--text); font-size: 0.88rem; font-family: inherit;
  padding: 0.55rem 0.85rem; outline: none; transition: border-color 0.15s;
  width: 100%; box-sizing: border-box;
}
.modal-slot :deep(.form-select:focus),
.modal-slot :deep(.form-input:focus) { border-color: var(--accent); }
.modal-slot :deep(.form-error) {
  background: rgba(192,57,43,0.1); border: 1px solid rgba(192,57,43,0.3);
  color: #e57373; border-radius: 8px; padding: 0.6rem 0.9rem; font-size: 0.82rem; margin: 0;
}

.modal-slot :deep(.modal-actions) { display: flex; gap: 0.75rem; justify-content: flex-end; margin-top: 0.25rem; padding-top: 1rem; border-top: 1px solid var(--line); }
.modal-slot :deep(.btn-cancel) {
  background: none; border: 1.5px solid var(--line); color: var(--muted);
  border-radius: 8px; padding: 0.55rem 1.2rem; font-size: 0.85rem; font-family: inherit;
  cursor: pointer; transition: all 0.15s;
}
.modal-slot :deep(.btn-cancel:hover) { border-color: #666; color: var(--text); }
.modal-slot :deep(.btn-save) {
  background: var(--accent); border: none; color: #fff; border-radius: 8px;
  padding: 0.55rem 1.4rem; font-size: 0.88rem; font-weight: 700; font-family: inherit;
  cursor: pointer; transition: all 0.15s;
}
.modal-slot :deep(.btn-save:hover:not(:disabled)) { background: var(--accent-hover, #c94d24); }
.modal-slot :deep(.btn-save:disabled) { opacity: 0.55; cursor: not-allowed; }
</style>
