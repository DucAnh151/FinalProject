<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.bookings }}</span>
      <div class="filter-bar">
        <select v-model="bookingFilter">
          <option value="">{{ ui.t.tickets.filterAll }}</option>
          <option value="PENDING">PENDING</option>
          <option value="CONFIRMED">CONFIRMED</option>
          <option value="CANCELLED">CANCELLED</option>
        </select>
      </div>
    </div>

    <div class="search-row">
      <input v-model.trim="bookingQuery" type="search" class="search-input" placeholder="Mã đơn, khách, tuyến, nhà xe..." @keyup.enter="searchBookings" />
      <button type="button" class="btn-search" @click="searchBookings">🔍 {{ ui.t.admin.search }}</button>
    </div>

    <!-- Filter by operator -->
    <div class="trip-filter-row" style="margin-bottom:1rem">
      <div class="filter-group-inline">
        <span class="filter-label-inline">Nhà xe</span>
        <div class="filter-chips">
          <button :class="['chip', { active: bookingOperatorFilter === '' }]" @click="bookingOperatorFilter = ''">Tất cả</button>
          <button v-for="op in uniqueBookingOperators" :key="op"
            :class="['chip', { active: bookingOperatorFilter === op }]" @click="bookingOperatorFilter = op">{{ op }}</button>
        </div>
      </div>
      <div class="filter-result">
        <span class="result-count"><strong>{{ filteredBookings.length }}</strong> / {{ bookingTotal }} đơn</span>
        <button v-if="bookingFilter || bookingOperatorFilter" class="btn-reset-filter"
          @click="bookingFilter = ''; bookingOperatorFilter = ''">✕ Xoá lọc</button>
      </div>
    </div>

    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ ui.t.admin.tableId }}</th>
          <th>{{ ui.t.admin.tableCustomer }}</th>
          <th>{{ ui.t.admin.tableRoute }}</th>
          <th>Nhà xe</th>
          <th>{{ ui.t.admin.tableTotal }}</th>
          <th>{{ ui.t.admin.tableBookedAt }}</th>
          <th>{{ ui.t.admin.tableStatus }}</th>
        </tr></thead>
        <tbody>
          <tr v-if="loadingBookings"><td colspan="7" class="loading">{{ ui.t.admin.loading }}</td></tr>
          <tr v-else-if="!filteredBookings.length"><td colspan="7" class="loading">{{ ui.t.admin.noData }}</td></tr>
          <tr v-for="b in filteredBookings" :key="b.id">
            <td class="mono">#{{ b.id }}</td>
            <td>{{ b.userName }}</td>
            <td>{{ b.origin }} → {{ b.destination }}</td>
            <td><span class="op-tag">{{ b.operatorName || '—' }}</span></td>
            <td class="mono">{{ formatPrice(b.totalAmount) }}</td>
            <td class="mono">{{ formatDateTime(b.createdAt) }}</td>
            <td><span :class="['badge', `badge-${b.status.toLowerCase()}`]">{{ b.status }}</span></td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pager :page="bookingPage" :size="PAGE_SIZE" :total="bookingTotal" @update:page="p => { bookingPage = p; loadBookings() }" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import Pager from '@/components/Pager/Pager.vue'
import './adminTab.css'

// Tab Đặt vé: danh sách phân trang + tìm kiếm + lọc trạng thái / nhà xe.
const emit = defineEmits(['total'])

const ui = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

const PAGE_SIZE = 20
const bookings       = ref([])
const bookingPage    = ref(1)
const bookingTotal   = ref(0)
const bookingQuery   = ref('')
const loadingBookings = ref(false)

const bookingFilter         = ref('')
const bookingOperatorFilter = ref('')

const uniqueBookingOperators = computed(() => [...new Set(bookings.value.map(b => b.operatorName).filter(Boolean))])

const filteredBookings = computed(() => {
  let list = bookings.value
  if (bookingFilter.value)         list = list.filter(b => b.status === bookingFilter.value)
  if (bookingOperatorFilter.value) list = list.filter(b => b.operatorName === bookingOperatorFilter.value)
  return list
})

onMounted(loadBookings)
watch(bookingTotal, n => emit('total', n), { immediate: true })
// Đổi bộ lọc trạng thái → về trang 1 và tải lại từ server
watch(bookingFilter, () => { bookingPage.value = 1; loadBookings() })

function searchBookings() { bookingPage.value = 1; loadBookings() }
function lastPage(total) { return Math.max(1, Math.ceil(total / PAGE_SIZE)) }

async function loadBookings() {
  loadingBookings.value = true
  try {
    const res = await adminApi.getBookings({
      page: bookingPage.value, size: PAGE_SIZE, q: bookingQuery.value || undefined, status: bookingFilter.value || undefined,
    })
    bookings.value = res.data.items
    bookingTotal.value = res.data.total
    if (!bookings.value.length && bookingPage.value > 1) { bookingPage.value = lastPage(bookingTotal.value); return loadBookings() }
  }
  catch { bookings.value = [] }
  finally { loadingBookings.value = false }
}
</script>
