<template>
  <div>
    <div class="tab-head">
      <span class="tab-title">{{ t.title }}</span>
    </div>

    <div class="toolbar">
      <input v-model.trim="query" type="search" class="search" :placeholder="t.search" @keyup.enter="reload" />
      <button type="button" class="btn-ghost" @click="reload">🔍</button>
      <div class="chips">
        <button v-for="s in STATUSES" :key="s" type="button" :class="['chip', { active: status === s }]"
          @click="setStatus(s)">{{ s ? ui.t.complaint.status[s] : t.all }}</button>
      </div>
    </div>

    <div v-if="message" :class="['alert', messageError ? 'alert-error' : 'alert-ok']">{{ message }}</div>

    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ t.colId }}</th><th>{{ t.colBooking }}</th><th>{{ t.colCustomer }}</th>
          <th>{{ t.colType }}</th><th>{{ t.colStatus }}</th><th>{{ t.colCreated }}</th><th></th>
        </tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="7" class="empty">{{ t.loading }}</td></tr>
          <tr v-else-if="!items.length"><td colspan="7" class="empty">{{ t.empty }}</td></tr>
          <tr v-for="c in items" :key="c.id">
            <td class="mono">#{{ c.id }}</td>
            <td class="mono">#{{ c.bookingId }}</td>
            <td>{{ c.userName }}<div class="sub">{{ c.userPhone }}</div></td>
            <td>{{ ui.t.complaint.types[c.type] || c.type }}</td>
            <td><span :class="['badge', 'b-' + c.status.toLowerCase()]">{{ ui.t.complaint.status[c.status] || c.status }}</span></td>
            <td class="sub">{{ fmt(c.createdAt) }}</td>
            <td><button type="button" class="act" @click="open(c.id)">{{ t.view }}</button></td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pager :page="page" :size="PAGE_SIZE" :total="total" @update:page="p => { page = p; load() }" />

    <Teleport to="body">
      <div v-if="detail" class="modal-overlay" @click.self="detail = null">
        <div class="modal-box" role="dialog">
          <div class="modal-header">
            <h2 class="modal-title">{{ t.detail }} #{{ detail.id }}</h2>
            <button type="button" class="modal-close" @click="detail = null">✕</button>
          </div>
          <div class="modal-body">
            <div v-if="formError" class="alert alert-error">{{ formError }}</div>
            <dl class="kv">
              <dt>{{ t.colBooking }}</dt><dd>#{{ detail.bookingId }}</dd>
              <dt>{{ t.colCustomer }}</dt><dd>{{ detail.userName }} · {{ detail.userPhone }}</dd>
              <dt>{{ t.route }}</dt><dd>{{ detail.route }}</dd>
              <dt>{{ t.departure }}</dt><dd>{{ fmt(detail.departure) }}</dd>
              <dt>{{ t.colType }}</dt><dd>{{ ui.t.complaint.types[detail.type] || detail.type }}</dd>
              <dt v-if="detail.claimedAmount != null">{{ t.claimed }}</dt>
              <dd v-if="detail.claimedAmount != null">{{ money(detail.claimedAmount) }}</dd>
              <dt>{{ t.reason }}</dt><dd class="pre">{{ detail.reason }}</dd>
            </dl>
            <div class="img-box">
              <span class="field-label">{{ t.image }}</span>
              <img v-if="detail.imageUrl" :src="resolveImageUrl(detail.imageUrl)" alt="" />
              <span v-else class="sub">{{ t.noImage }}</span>
            </div>

            <template v-if="detail.status === 'PENDING'">
              <label>{{ t.refundAmount }}
                <input v-model.number="refundAmount" type="number" min="1" step="1" />
                <span class="sub">{{ t.refundMax }}</span>
              </label>
              <label>{{ t.adminNote }}
                <textarea v-model.trim="adminNote" rows="3" :maxlength="COMPLAINT_REASON_MAX"></textarea>
              </label>
              <div class="modal-actions">
                <button type="button" class="btn-danger" :disabled="busy" @click="reject">{{ t.reject }}</button>
                <button type="button" class="btn-primary" :disabled="busy" @click="approve">{{ t.approve }}</button>
              </div>
            </template>
            <template v-else>
              <dl class="kv">
                <dt>{{ t.colStatus }}</dt><dd>{{ ui.t.complaint.status[detail.status] }}</dd>
                <dt v-if="detail.refundAmount != null">{{ ui.t.complaint.refunded }}</dt>
                <dd v-if="detail.refundAmount != null">{{ money(detail.refundAmount) }}</dd>
                <dt>{{ t.adminNote }}</dt><dd class="pre">{{ detail.adminNote || '—' }}</dd>
              </dl>
              <div class="modal-actions">
                <button type="button" class="btn-ghost" @click="detail = null">{{ t.close }}</button>
              </div>
            </template>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import Pager from '@/components/Pager/Pager.vue'
import { useUiStore } from '@/store/modules/ui'
import { COMPLAINT_REASON_MAX } from '@/constants/businessRules'
import * as complaintApi from '@/domains/pam/complaint'
import { resolveImageUrl } from '@/utils/imageUrl'

// BR-20: admin xem, duyệt (nhập số tiền hoàn) hoặc từ chối khiếu nại hoàn tiền
const PAGE_SIZE = 20
const STATUSES = ['', 'PENDING', 'APPROVED', 'REJECTED']

const ui = useUiStore()
const t = computed(() => ui.t.complaintTab)

const items = ref([])
const total = ref(0)
const page = ref(1)
const query = ref('')
const status = ref('PENDING')
const loading = ref(false)
const message = ref('')
const messageError = ref(false)

const detail = ref(null)
const refundAmount = ref(null)
const adminNote = ref('')
const busy = ref(false)
const formError = ref('')

const money = (v) => (v == null ? '—' : Number(v).toLocaleString('vi-VN') + 'đ')
const fmt = (iso) => (iso ? new Date(iso).toLocaleString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '')

function notify(text, isError = false) {
  message.value = text
  messageError.value = isError
}

async function load() {
  loading.value = true
  try {
    const res = await complaintApi.getAdminComplaints({ page: page.value, size: PAGE_SIZE, q: query.value, status: status.value })
    items.value = res.data.items
    total.value = res.data.total
  } catch (e) {
    notify(e.response?.data?.error || t.value.loadFailed, true)
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

function setStatus(s) {
  status.value = s
  reload()
}

async function open(id) {
  formError.value = ''
  try {
    const res = await complaintApi.getAdminComplaint(id)
    detail.value = res.data
    refundAmount.value = res.data.claimedAmount
    adminNote.value = ''
  } catch (e) {
    notify(e.response?.data?.error || t.value.loadFailed, true)
  }
}

async function handle(action, payload, successText) {
  busy.value = true
  formError.value = ''
  try {
    await action(detail.value.id, payload)
    detail.value = null
    notify(successText)
    await load()
  } catch (e) {
    formError.value = e.response?.data?.error || t.value.failed
  } finally {
    busy.value = false
  }
}

function approve() {
  if (!refundAmount.value || refundAmount.value <= 0) {
    formError.value = t.value.needAmount
    return
  }
  if (!confirm(t.value.confirmApprove)) return
  handle(complaintApi.approveComplaint, { refundAmount: refundAmount.value, adminNote: adminNote.value }, t.value.done)
}

function reject() {
  if (!adminNote.value) {
    formError.value = t.value.needNote
    return
  }
  handle(complaintApi.rejectComplaint, { adminNote: adminNote.value }, t.value.done)
}

onMounted(load)
</script>

<style scoped>
.tab-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 0.75rem; }
.tab-title { font-weight: 700; font-size: 1.05rem; color: var(--text); }
.sub { font-size: 0.72rem; color: var(--muted); }
.mono { font-family: monospace; font-size: 0.8rem; }
.empty { text-align: center; padding: 1.5rem; color: var(--muted); }
.pre { white-space: pre-line; }

.toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: 0.5rem; margin-bottom: 0.9rem; }
.search {
  border: 1.5px solid var(--line); border-radius: 8px; padding: 0.45rem 0.75rem; font-size: 0.85rem;
  background: var(--input-bg); color: var(--text); min-width: 260px; font-family: inherit;
}
.chips { display: flex; gap: 0.35rem; margin-left: 0.5rem; }
.chip { border: 1.5px solid var(--line); background: var(--panel); color: var(--text); border-radius: 16px; padding: 0.3rem 0.8rem; font-size: 0.78rem; cursor: pointer; font-family: inherit; }
.chip.active { background: var(--accent); border-color: var(--accent); color: #fff; }

.table-wrap { overflow-x: auto; border: 1.5px solid var(--line); border-radius: 10px; background: var(--panel); }
table { width: 100%; border-collapse: collapse; font-size: 0.85rem; }
th, td { padding: 0.65rem 0.85rem; text-align: left; border-bottom: 1px solid var(--line); color: var(--text); }
th { font-size: 0.72rem; text-transform: uppercase; letter-spacing: 0.5px; color: var(--muted); }
.badge { padding: 0.15rem 0.55rem; border-radius: 10px; font-size: 0.72rem; font-weight: 600; }
.b-pending { background: rgba(230, 160, 30, 0.18); color: #b97a0a; }
.b-approved { background: rgba(45, 122, 79, 0.15); color: #2d7a4f; }
.b-rejected { background: rgba(192, 57, 43, 0.12); color: #c0392b; }
.act { border: 1px solid var(--line); background: var(--panel); color: var(--text); border-radius: 6px; cursor: pointer; padding: 0.25rem 0.6rem; font-family: inherit; }

.btn-primary {
  background: var(--accent); color: #fff; border: none; border-radius: 8px;
  padding: 0.5rem 1.1rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.btn-danger {
  background: transparent; color: #c0392b; border: 1.5px solid #c0392b; border-radius: 8px;
  padding: 0.5rem 1.1rem; font-size: 0.85rem; font-weight: 700; cursor: pointer; font-family: inherit;
}
.btn-primary:disabled, .btn-danger:disabled { opacity: 0.6; cursor: not-allowed; }
.btn-ghost {
  background: transparent; color: var(--text); border: 1.5px solid var(--line); border-radius: 8px;
  padding: 0.45rem 0.9rem; font-size: 0.85rem; cursor: pointer; font-family: inherit;
}

.alert { padding: 0.65rem 0.9rem; border-radius: 8px; font-size: 0.83rem; margin-bottom: 1rem; }
.alert-ok { background: #edf7f1; color: #2d7a4f; border: 1px solid #b8dfc8; }
.alert-error { background: #fdf0ef; color: #c0392b; border: 1px solid #f5c6c2; }

.modal-overlay {
  position: fixed; inset: 0; background: rgba(0, 0, 0, 0.55); display: flex;
  align-items: center; justify-content: center; z-index: 300; padding: 1rem;
}
.modal-box {
  background: var(--panel); color: var(--text); border-radius: 12px; width: 100%; max-width: 620px;
  max-height: 90vh; overflow-y: auto; box-shadow: 0 12px 40px rgba(0, 0, 0, 0.4);
}
.modal-header { display: flex; align-items: center; justify-content: space-between; padding: 1rem 1.25rem; border-bottom: 1px solid var(--line); }
.modal-title { margin: 0; font-size: 1.05rem; }
.modal-close { background: none; border: none; font-size: 1rem; cursor: pointer; color: var(--muted); }
.modal-body { display: flex; flex-direction: column; gap: 0.85rem; padding: 1.25rem; }
.modal-body label { display: flex; flex-direction: column; gap: 0.3rem; font-size: 0.75rem; font-weight: 600; color: var(--muted); }
.modal-body input, .modal-body textarea {
  border: 1.5px solid var(--line); border-radius: 7px; padding: 0.5rem 0.75rem; font-size: 0.88rem;
  background: var(--input-bg); color: var(--text); font-family: inherit;
}
.kv { display: grid; grid-template-columns: 140px 1fr; gap: 0.35rem 0.75rem; margin: 0; font-size: 0.85rem; }
.kv dt { color: var(--muted); font-weight: 600; }
.kv dd { margin: 0; }
.field-label { font-size: 0.75rem; font-weight: 600; color: var(--muted); display: block; margin-bottom: 0.3rem; }
.img-box img { max-width: 100%; max-height: 320px; border-radius: 8px; border: 1px solid var(--line); }
.modal-actions { display: flex; justify-content: flex-end; gap: 0.6rem; }
</style>
