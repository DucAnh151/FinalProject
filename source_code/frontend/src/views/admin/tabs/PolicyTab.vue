<template>
  <div>
    <div class="tab-head">
      <span class="tab-title">{{ t.title }}</span>
    </div>
    <p class="tab-note">{{ t.note }}</p>

    <div v-if="message" :class="['alert', messageError ? 'alert-error' : 'alert-ok']">{{ message }}</div>

    <form v-if="form" class="edit-form" @submit.prevent="save">
      <label>{{ t.pick }}
        <select v-model="slug" @change="pick">
          <option v-for="p in items" :key="p.slug" :value="p.slug">{{ p.title }} ({{ p.slug }})</option>
        </select>
      </label>
      <label>{{ t.subject }} *
        <input v-model.trim="form.title" type="text" maxlength="200" required />
      </label>
      <label>{{ t.content }} *
        <textarea v-model="form.content" rows="16" :maxlength="POLICY_CONTENT_MAX" required></textarea>
      </label>
      <div class="foot">
        <span class="sub">{{ t.updatedAt }}: {{ updatedAt }}</span>
        <button type="submit" class="btn-primary" :disabled="saving">{{ saving ? t.saving : t.save }}</button>
      </div>
    </form>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as policyApi from '@/domains/pam/policy'

// Admin sửa nội dung trang Quy định (văn bản thuần, không HTML)
const POLICY_CONTENT_MAX = 20000
const ui = useUiStore()
const t = computed(() => ui.t.policyTab)

const items = ref([])
const slug = ref('')
const form = ref(null)
const saving = ref(false)
const message = ref('')
const messageError = ref(false)

const updatedAt = computed(() => {
  const cur = items.value.find(p => p.slug === slug.value)
  return cur?.updatedAt ? new Date(cur.updatedAt).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '—'
})

function notify(text, isError = false) {
  message.value = text
  messageError.value = isError
}

function pick() {
  const cur = items.value.find(p => p.slug === slug.value)
  form.value = cur ? { title: cur.title, content: cur.content } : null
}

async function load() {
  try {
    const res = await policyApi.getPolicies()
    items.value = res.data
    if (!slug.value) slug.value = items.value[0]?.slug || ''
    pick()
  } catch (e) {
    notify(e.response?.data?.error || t.value.loadFailed, true)
  }
}

async function save() {
  saving.value = true
  try {
    const res = await policyApi.updatePolicy(slug.value, { title: form.value.title, content: form.value.content })
    items.value = items.value.map(p => (p.slug === slug.value ? res.data : p))
    notify(t.value.saved)
  } catch (e) {
    notify(e.response?.data?.error || t.value.saveFailed, true)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.tab-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.5rem; }
.tab-title { font-weight: 700; font-size: 1.05rem; color: var(--text); }
.tab-note { font-size: 0.8rem; color: var(--muted); margin: 0 0 1rem; }
.sub { font-size: 0.75rem; color: var(--muted); }

.edit-form {
  display: flex; flex-direction: column; gap: 0.9rem; max-width: 760px;
  background: var(--panel); border: 1.5px solid var(--line); border-radius: 10px; padding: 1.25rem;
}
.edit-form label { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.edit-form input, .edit-form select, .edit-form textarea {
  border: 1.5px solid var(--line); border-radius: 7px; padding: 0.55rem 0.75rem; font-size: 0.88rem;
  background: var(--input-bg); color: var(--text); font-family: inherit;
}
.foot { display: flex; align-items: center; justify-content: space-between; }

.btn-primary {
  background: var(--accent); color: #fff; border: none; border-radius: 8px;
  padding: 0.55rem 1.2rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }

.alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; margin-bottom: 1rem; max-width: 760px; }
.alert-ok { background: #edf7f1; color: #2d7a4f; border: 1px solid #b8dfc8; }
.alert-error { background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
</style>
