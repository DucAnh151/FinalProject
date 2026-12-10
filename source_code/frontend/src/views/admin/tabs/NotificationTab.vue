<template>
  <div>
    <div class="tab-head">
      <span class="tab-title">{{ t.title }}</span>
    </div>
    <p class="tab-note">{{ t.note }}</p>

    <div v-if="message" :class="['alert', messageError ? 'alert-error' : 'alert-ok']">{{ message }}</div>

    <form class="send-form" @submit.prevent="send">
      <label>{{ t.target }}
        <select v-model="form.target">
          <option value="ALL_CUSTOMERS">{{ t.allCustomers }}</option>
          <option value="ALL_DRIVERS">{{ t.allDrivers }}</option>
          <option value="ALL">{{ t.everyone }}</option>
          <option value="USER">{{ t.oneUser }}</option>
        </select>
      </label>

      <div v-if="form.target === 'USER'" class="user-picker">
        <label>{{ t.findUser }}
          <div class="inline">
            <input v-model.trim="userQuery" type="search" :placeholder="t.findUserHint" @keyup.enter.prevent="findUsers" />
            <button type="button" class="btn-ghost" :disabled="searching" @click="findUsers">🔍</button>
          </div>
        </label>
        <select v-if="userResults.length" v-model="form.userId" required>
          <option value="">—</option>
          <option v-for="u in userResults" :key="u.id" :value="u.id">
            #{{ u.id }} {{ u.fullName }} ({{ u.role }}) {{ u.phone || u.email || '' }}
          </option>
        </select>
      </div>

      <label>{{ t.subject }} *
        <input v-model.trim="form.title" type="text" maxlength="200" required />
      </label>
      <label>{{ t.content }} *
        <textarea v-model.trim="form.content" rows="5" maxlength="2000" required></textarea>
      </label>

      <div class="actions">
        <button type="submit" class="btn-primary" :disabled="sending">{{ sending ? t.sending : t.send }}</button>
      </div>
    </form>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'

// PYC-01 §3.4: admin gửi thông báo tới tất cả khách / tất cả tài xế / tất cả / một tài khoản.
const ui = useUiStore()
const t = computed(() => ui.t.notifyTab)

const form = ref({ target: 'ALL_CUSTOMERS', userId: '', title: '', content: '' })
const userQuery = ref('')
const userResults = ref([])
const searching = ref(false)
const sending = ref(false)
const message = ref('')
const messageError = ref(false)

function notify(text, isError = false) {
  message.value = text
  messageError.value = isError
}

async function findUsers() {
  if (!userQuery.value) return
  searching.value = true
  try {
    const res = await adminApi.getUsers({ q: userQuery.value, size: 10 })
    userResults.value = res.data.items.filter(u => u.role !== 'ADMIN')
    form.value.userId = ''
    if (!userResults.value.length) notify(t.value.noUser, true)
    else message.value = ''
  } catch (e) {
    notify(e.response?.data?.error || t.value.searchFailed, true)
  } finally {
    searching.value = false
  }
}

async function send() {
  if (form.value.target === 'USER' && !form.value.userId) {
    notify(t.value.pickUser, true)
    return
  }
  sending.value = true
  try {
    const res = await adminApi.sendNotification({
      target: form.value.target,
      userId: form.value.target === 'USER' ? Number(form.value.userId) : null,
      title: form.value.title,
      content: form.value.content,
    })
    notify(t.value.sentTo.replace('#N', res.data.sent))
    form.value.title = ''
    form.value.content = ''
  } catch (e) {
    notify(e.response?.data?.error || t.value.sendFailed, true)
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.tab-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.5rem; }
.tab-title { font-weight: 700; font-size: 1.05rem; color: var(--text); }
.tab-note { font-size: 0.8rem; color: var(--muted); margin: 0 0 1rem; }

.send-form {
  display: flex; flex-direction: column; gap: 0.9rem; max-width: 620px;
  background: var(--panel); border: 1.5px solid var(--line); border-radius: 10px; padding: 1.25rem;
}
.send-form label { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.send-form input, .send-form select, .send-form textarea {
  border: 1.5px solid var(--line); border-radius: 7px; padding: 0.55rem 0.75rem; font-size: 0.88rem;
  background: var(--input-bg); color: var(--text); font-family: inherit;
}
.user-picker { display: flex; flex-direction: column; gap: 0.6rem; }
.inline { display: flex; gap: 0.5rem; }
.inline input { flex: 1; }
.actions { display: flex; justify-content: flex-end; }

.btn-primary {
  background: var(--accent); color: #fff; border: none; border-radius: 8px;
  padding: 0.55rem 1.2rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.btn-primary:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-ghost {
  background: transparent; color: var(--text); border: 1.5px solid var(--line); border-radius: 8px;
  padding: 0.4rem 0.9rem; cursor: pointer;
}

.alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; margin-bottom: 1rem; max-width: 620px; }
.alert-ok { background: #edf7f1; color: #2d7a4f; border: 1px solid #b8dfc8; }
.alert-error { background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }
</style>
