<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.users }}</span>
      <div style="display:flex;gap:0.5rem;align-items:center">
        <button class="btn-add-trip" @click="openAddUser">+ Thêm tài khoản</button>
        <div class="filter-bar">
          <select v-model="userFilter">
            <option value="">{{ ui.t.admin.allRoles }}</option>
            <option value="CUSTOMER">CUSTOMER</option>
            <option value="DRIVER">DRIVER</option>
            <option value="ADMIN">ADMIN</option>
          </select>
        </div>
      </div>
    </div>
    <div class="search-row">
      <input v-model.trim="userQuery" type="search" class="search-input" placeholder="Mã, tên, email, SĐT..." @keyup.enter="searchUsers" />
      <button type="button" class="btn-search" @click="searchUsers">🔍 {{ ui.t.admin.search }}</button>
    </div>
    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ ui.t.admin.tableId }}</th>
          <th>{{ ui.t.admin.tableFullName }}</th>
          <th>{{ ui.t.admin.tableEmail }}</th>
          <th>{{ ui.t.admin.tableRole }}</th>
          <th>Ví</th>
          <th>Hạng</th>
          <th>{{ ui.t.admin.tableActive }}</th>
          <th>{{ ui.t.admin.tableCreated }}</th>
          <th style="width:140px">···</th>
        </tr></thead>
        <tbody>
          <tr v-if="loadingUsers"><td colspan="9" class="loading">{{ ui.t.admin.loading }}</td></tr>
          <tr v-else-if="!filteredUsers.length"><td colspan="9" class="loading">{{ ui.t.admin.noData }}</td></tr>
          <tr v-for="u in filteredUsers" :key="u.id">
            <td class="mono">#{{ u.id }}</td>
            <td>
              <strong>{{ u.fullName }}</strong>
              <div class="mono" style="font-size:0.72rem;color:var(--muted)">{{ u.phone || '—' }}</div>
            </td>
            <td class="mono" style="font-size:0.78rem">{{ u.email || '—' }}</td>
            <td><span :class="['badge', `badge-role-${u.role.toLowerCase()}`]">{{ u.role }}</span></td>
            <td class="mono" style="font-size:0.78rem">{{ formatPrice(u.walletBalance || 0) }}</td>
            <td :key="`tier-${u.id}-${u.loyaltyTier}`">
                <span v-if="u.loyaltyTier === 'VIP_CUSTOMER'" class="badge" style="background:rgba(245,158,11,0.15);color:#d97706">VIP ⭐</span>
                <span v-else class="mono" style="font-size:0.72rem">STD</span>
            </td>
            <td><span :class="['badge', u.isActive ? 'badge-open' : 'badge-cancelled']">
                {{ u.isActive ? 'Active' : 'Inactive' }}
              </span>
              <!-- BR-19: khoá tạm do nhập sai mật khẩu/PIN quá 5 lần -->
              <span v-if="u.loginLockedUntil || u.pinLockedUntil" class="badge badge-cancelled"
                :title="`Khoá tạm đến ${formatDateTime(u.loginLockedUntil || u.pinLockedUntil)}`"
                style="margin-left:0.3rem">Khoá tạm</span>
            </td>
            <td class="mono">{{ formatDate(u.createdAt) }}</td>
            <td><div class="action-btns">
                <!-- Không cho sửa ADMIN -->
                <button v-if="u.role !== 'ADMIN'" class="act-btn act-edit" title="Sửa thông tin" @click="openEditUser(u)">✏️</button>
                <!-- Chỉ nạp tiền cho CUSTOMER -->
                <button v-if="u.role === 'CUSTOMER'" class="act-btn act-open" title="Nạp tiền" @click="openTopupUser(u)">💰</button>
                <!-- Chỉ nâng VIP cho CUSTOMER chưa VIP -->
                <button v-if="u.role === 'CUSTOMER' && u.loyaltyTier !== 'VIP_CUSTOMER'" class="act-btn" title="Nâng VIP"
                  style="font-size:0.8rem" @click="promoteVip(u)">⭐</button>
                <!-- Xóa: chỉ cho CUSTOMER -->
                <button v-if="u.role === 'CUSTOMER'" class="act-btn act-delete" title="Xóa tài khoản"
                  @click="deleteUser(u)">🗑️</button>
                <!-- BR-19: mở khoá sớm khi đang bị khoá tạm -->
                <button v-if="u.role !== 'ADMIN' && (u.loginLockedUntil || u.pinLockedUntil)" class="act-btn act-open"
                  title="Mở khoá tạm (nhập sai quá 5 lần)" @click="unlockUser(u)">🔑</button>
                <!-- Khóa/mở: không áp dụng cho ADMIN -->
                <button v-if="u.role !== 'ADMIN'" class="act-btn" :title="u.isActive ? 'Khóa tài khoản' : 'Mở khóa'"
                  :style="u.isActive ? 'color:#c0392b' : 'color:#2d7a4f'"
                  @click="toggleUserActive(u)">{{ u.isActive ? '🔒' : '🔓' }}</button>
                </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pager :page="userPage" :size="PAGE_SIZE" :total="userTotal" @update:page="p => { userPage = p; loadUsers() }" />

    <!-- MODAL: Thêm tài khoản mới -->
    <BaseModal v-if="showUserModal && !editingUser" title="Thêm tài khoản mới" max-width="480px" @close="showUserModal = false">
    <form @submit.prevent="submitUserForm" class="modal-form">

      <div class="form-row">
        <label class="form-label">Họ và tên *</label>
        <input v-model="userForm.fullName" type="text" class="form-input" required
          placeholder="Nguyễn Văn A" />
      </div>

      <div class="form-row-2">
        <div class="form-col">
          <label class="form-label">Số điện thoại</label>
          <input v-model="userForm.phone" type="tel" class="form-input"
            placeholder="0901234567" />
        </div>
        <div class="form-col">
          <label class="form-label">Email</label>
          <input v-model="userForm.email" type="email" class="form-input"
            placeholder="email@gmail.com" />
        </div>
      </div>

      <div class="form-row">
        <label class="form-label">Mật khẩu * (tối thiểu 6 ký tự)</label>
        <input v-model="userForm.password" type="password" class="form-input"
          placeholder="••••••" />
      </div>

      <div class="form-row">
        <label class="form-label">Vai trò</label>
        <select v-model="userForm.role" class="form-select">
          <option value="CUSTOMER">CUSTOMER</option>
          <option value="DRIVER">DRIVER</option>
        </select>
      </div>

      <p v-if="userFormError" class="form-error">{{ userFormError }}</p>

      <div class="modal-actions">
        <button type="button" class="btn-cancel" @click="showUserModal = false">Hủy</button>
        <button type="submit" class="btn-save" :disabled="savingUser">
          {{ savingUser ? 'Đang lưu...' : 'Tạo tài khoản' }}
        </button>
      </div>
    </form>
    </BaseModal>

    <!-- MODAL: Sửa tài khoản (chỉ đổi mật khẩu, còn lại readonly) -->
    <BaseModal v-if="showUserModal && editingUser" title="Đặt lại mật khẩu" max-width="480px" @close="showUserModal = false">
    <form @submit.prevent="submitUserForm" class="modal-form">

      <!-- Thông tin readonly -->
      <div class="form-row">
        <label class="form-label">Họ và tên</label>
        <input :value="editingUser.fullName" type="text" class="form-input" readonly
          style="background:var(--tag-bg);color:var(--muted);cursor:not-allowed" />
      </div>

      <div class="form-row-2">
        <div class="form-col">
          <label class="form-label">Số điện thoại</label>
          <input :value="editingUser.phone || '—'" type="text" class="form-input" readonly
            style="background:var(--tag-bg);color:var(--muted);cursor:not-allowed" />
        </div>
        <div class="form-col">
          <label class="form-label">Email</label>
          <input :value="editingUser.email || '—'" type="text" class="form-input" readonly
            style="background:var(--tag-bg);color:var(--muted);cursor:not-allowed" />
        </div>
      </div>

      <div class="form-row">
        <label class="form-label">Vai trò hiện tại</label>
        <input :value="editingUser.role" type="text" class="form-input" readonly
          style="background:var(--tag-bg);color:var(--muted);cursor:not-allowed" />
      </div>

      <!-- Đổi mật khẩu -->
      <div style="border-top:1px solid var(--line);padding-top:1rem;margin-top:0.25rem">
        <div class="form-row">
          <label class="form-label">Mật khẩu mới
            <span style="color:var(--muted);font-weight:400;text-transform:none;letter-spacing:0">
              (để trống nếu không đổi)
            </span>
          </label>
          <input v-model="userForm.password" type="password" class="form-input"
            placeholder="Tối thiểu 6 ký tự" />
        </div>
        <div class="form-row">
          <label class="form-label">Xác nhận mật khẩu mới</label>
          <input v-model="userForm.confirmPassword" type="password" class="form-input"
            placeholder="Nhập lại mật khẩu mới" />
        </div>
      </div>

      <p v-if="userFormError" class="form-error">{{ userFormError }}</p>

      <div class="modal-actions">
        <button type="button" class="btn-cancel" @click="showUserModal = false">Hủy</button>
        <button type="submit" class="btn-save" :disabled="savingUser">
          {{ savingUser ? 'Đang lưu...' : 'Cập nhật mật khẩu' }}
        </button>
      </div>
    </form>
    </BaseModal>

    <!-- MODAL: Nạp tiền hộ -->
    <BaseModal v-if="showTopupModal" title="Nạp tiền hộ" max-width="400px" @close="showTopupModal = false">
    <form @submit.prevent="submitTopup" class="modal-form">

      <div style="background:var(--tag-bg);border-radius:8px;padding:0.85rem 1rem;margin-bottom:0.5rem">
        <div style="font-size:0.78rem;color:var(--muted)">Tài khoản</div>
        <div style="font-weight:600;margin-top:0.2rem">{{ topupUser?.fullName }}</div>
        <div style="font-size:0.8rem;color:var(--muted)">
          Số dư hiện tại: <strong style="color:var(--accent)">{{ formatPrice(topupUser?.walletBalance || 0) }}</strong>
        </div>
      </div>

      <div class="form-row">
        <label class="form-label">Số tiền nạp (đ) *</label>
        <input v-model="topupAmount" type="number" min="10000" step="10000"
          class="form-input" placeholder="VD: 100000" required />
      </div>

      <div style="display:grid;grid-template-columns:repeat(2,1fr);gap:0.5rem;margin-bottom:0.5rem">
        <button v-for="amt in [50000,100000,200000,500000]" :key="amt"
          type="button" class="btn-amt" @click="topupAmount = amt">
          +{{ formatPrice(amt) }}
        </button>
      </div>

      <p v-if="topupFormError" class="form-error">{{ topupFormError }}</p>

      <div class="modal-actions">
        <button type="button" class="btn-cancel" @click="showTopupModal = false">Hủy</button>
        <button type="submit" class="btn-save" :disabled="savingTopup">
          {{ savingTopup ? 'Đang nạp...' : 'Xác nhận nạp tiền' }}
        </button>
      </div>
    </form>
    </BaseModal>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import Pager from '@/components/Pager/Pager.vue'
import BaseModal from '@/components/BaseModal/BaseModal.vue'
import './adminTab.css'

// Tab Người dùng: danh sách phân trang + tìm kiếm + CRUD (BR-14), nạp tiền hộ, nâng VIP, mở khoá tạm (BR-19).
const ui = useUiStore()
const { formatPrice, formatDateTime, formatDate } = useFormat()

const PAGE_SIZE = 20
const users       = ref([])
const userPage    = ref(1)
const userTotal   = ref(0)
const userQuery   = ref('')
const userFilter  = ref('')
const loadingUsers = ref(false)

const showUserModal  = ref(false)
const showTopupModal = ref(false)
const editingUser    = ref(null)
const topupUser      = ref(null)
const savingUser     = ref(false)
const savingTopup    = ref(false)
const userFormError  = ref('')
const topupFormError = ref('')
const topupAmount    = ref('')

const userForm = ref({
  fullName: '', phone: '', email: '', password: '', confirmPassword: '', role: 'CUSTOMER'
})

const filteredUsers = computed(() =>
  userFilter.value ? users.value.filter(u => u.role === userFilter.value) : users.value
)

onMounted(loadUsers)
// Đổi bộ lọc role → về trang 1 và tải lại từ server
watch(userFilter, () => { userPage.value = 1; loadUsers() })

function searchUsers() { userPage.value = 1; loadUsers() }
function lastPage(total) { return Math.max(1, Math.ceil(total / PAGE_SIZE)) }

async function loadUsers() {
  loadingUsers.value = true
  try {
    const res = await adminApi.getUsers({
      page: userPage.value, size: PAGE_SIZE, q: userQuery.value || undefined, role: userFilter.value || undefined,
    })
    users.value = res.data.items.map(u => ({
      ...u,
      walletBalance: u.walletBalance || 0,
      loyaltyTier:   u.loyaltyTier || 'STANDARD',
    }))
    userTotal.value = res.data.total
    if (!users.value.length && userPage.value > 1) { userPage.value = lastPage(userTotal.value); return loadUsers() }
  } catch { users.value = [] }
  finally { loadingUsers.value = false }
}

function openAddUser() {
  editingUser.value = null
  userFormError.value = ''
  userForm.value = { fullName: '', phone: '', email: '', password: '', confirmPassword: '', role: 'CUSTOMER' }
  showUserModal.value = true
}

function openEditUser(u) {
  editingUser.value = u
  userFormError.value = ''
  userForm.value = {
    fullName:        '',
    phone:           '',
    email:           '',
    password:        '',
    confirmPassword: '',
    role:            'CUSTOMER',
  }
  showUserModal.value = true
}

async function submitUserForm() {
  userFormError.value = ''
  const f = userForm.value

  // ── CHẾ ĐỘ SỬA: chỉ đổi mật khẩu ──
  if (editingUser.value) {
    if (!f.password) {
      showUserModal.value = false
      return
    }
    if (f.password.length < 6) { userFormError.value = 'Mật khẩu tối thiểu 6 ký tự'; return }
    if (f.password !== f.confirmPassword) { userFormError.value = 'Mật khẩu xác nhận không khớp'; return }

    savingUser.value = true
    try {
      await adminApi.resetUserPassword(editingUser.value.id, {
        newPassword: f.password,
      })
      showUserModal.value = false
    } catch (e) {
      userFormError.value = e.response?.data?.error || 'Lỗi khi cập nhật mật khẩu'
    } finally {
      savingUser.value = false
    }
    return
  }

  // ── CHẾ ĐỘ TẠO MỚI ──
  if (!f.fullName?.trim()) { userFormError.value = 'Họ tên là bắt buộc'; return }
  if (!f.phone && !f.email) { userFormError.value = 'Cần SĐT hoặc email'; return }
  if (!f.password || f.password.length < 6) { userFormError.value = 'Mật khẩu tối thiểu 6 ký tự'; return }

  savingUser.value = true
  try {
    await adminApi.createUser({
      fullName: f.fullName,
      phone:    f.phone || null,
      email:    f.email || null,
      password: f.password,
      role:     f.role,
    })
    loadUsers()
    showUserModal.value = false
  } catch (e) {
    userFormError.value = e.response?.data?.error || 'Lỗi khi tạo tài khoản'
  } finally {
    savingUser.value = false
  }
}

async function toggleUserActive(u) {
  const action = u.isActive ? 'khóa' : 'mở khóa'
  if (!confirm(`Bạn có chắc muốn ${action} tài khoản ${u.fullName}?`)) return
  try {
    await adminApi.updateUser(u.id, { isActive: !u.isActive })
    const idx = users.value.findIndex(x => x.id === u.id)
    if (idx !== -1) users.value[idx].isActive = !u.isActive
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi thay đổi trạng thái')
  }
}

// BR-19: admin mở khoá sớm tài khoản bị khoá tạm 15 phút
async function unlockUser(u) {
  if (!confirm(`Mở khoá đăng nhập / PIN cho ${u.fullName}?`)) return
  try {
    const res = await adminApi.unlockUser(u.id)
    const idx = users.value.findIndex(x => x.id === u.id)
    if (idx !== -1) users.value.splice(idx, 1, { ...users.value[idx], ...res.data })
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi mở khoá')
  }
}

async function promoteVip(u) {
  if (!confirm(`Nâng ${u.fullName} lên VIP_CUSTOMER?`)) return
  try {
    await adminApi.upgradeUserVip(u.id)
    const idx = users.value.findIndex(x => x.id === u.id)
    if (idx !== -1) {
      // Dùng splice để Vue detect thay đổi
      users.value.splice(idx, 1, { ...users.value[idx], loyaltyTier: 'VIP_CUSTOMER' })
    }
    alert(`✅ Đã nâng ${u.fullName} lên VIP!`)
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi nâng VIP')
  }
}

async function deleteUser(u) {
  if (!confirm(`Xóa tài khoản "${u.fullName}"?\nTài khoản sẽ bị khóa và ẩn khỏi danh sách.`)) return
  try {
    await adminApi.deleteUser(u.id)
    loadUsers()
    if (showUserModal.value && editingUser.value?.id === u.id) {
      showUserModal.value = false
    }
  } catch (e) {
    alert(e.response?.data?.error || 'Lỗi khi xóa tài khoản')
  }
}

function openTopupUser(u) {
  topupUser.value = u
  topupAmount.value = ''
  topupFormError.value = ''
  showTopupModal.value = true
}

async function submitTopup() {
  topupFormError.value = ''
  const amount = Number(topupAmount.value)
  if (!amount || amount < 10000) {
    topupFormError.value = 'Số tiền tối thiểu 10.000đ'; return
  }
  savingTopup.value = true
  try {
    const res = await adminApi.topupUser(topupUser.value.id, { amount })
    const idx = users.value.findIndex(u => u.id === topupUser.value.id)
    if (idx !== -1) users.value[idx].walletBalance = res.data.walletBalance
    showTopupModal.value = false
  } catch (e) {
    topupFormError.value = e.response?.data?.error || 'Lỗi khi nạp tiền'
  } finally {
    savingTopup.value = false
  }
}
</script>
