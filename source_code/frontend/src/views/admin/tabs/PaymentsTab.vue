<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.payments }}</span>
    </div>
    <div class="search-row">
      <input v-model.trim="paymentQuery" type="search" class="search-input" placeholder="Mã giao dịch, mã đơn, cổng..." @keyup.enter="searchPayments" />
      <button type="button" class="btn-search" @click="searchPayments">🔍 {{ ui.t.admin.search }}</button>
    </div>
    <div class="table-wrap">
      <table>
        <thead><tr>
          <th>{{ ui.t.admin.tableId }}</th>
          <th>{{ ui.t.admin.tableBooking }}</th>
          <th>{{ ui.t.admin.tableGateway }}</th>
          <th>{{ ui.t.admin.tablePrice }}</th>
          <th>{{ ui.t.admin.tablePaidAt }}</th>
          <th>{{ ui.t.admin.tableStatus }}</th>
        </tr></thead>
        <tbody>
          <tr v-if="loadingPayments"><td colspan="6" class="loading">{{ ui.t.admin.loading }}</td></tr>
          <tr v-else-if="!payments.length"><td colspan="6" class="loading">{{ ui.t.admin.noData }}</td></tr>
          <tr v-for="p in payments" :key="p.id">
            <td class="mono">#{{ p.id }}</td>
            <td class="mono">#{{ p.bookingId }}</td>
            <td><span :class="['badge', `badge-gw-${p.gateway.toLowerCase()}`]">{{ p.gateway }}</span></td>
            <td class="mono">{{ formatPrice(p.amount) }}</td>
            <td class="mono">{{ p.paidAt ? formatDateTime(p.paidAt) : '—' }}</td>
            <td><span :class="['badge', `badge-pay-${p.status.toLowerCase()}`]">{{ p.status }}</span></td>
          </tr>
        </tbody>
      </table>
    </div>
    <Pager :page="paymentPage" :size="PAGE_SIZE" :total="paymentTotal" @update:page="p => { paymentPage = p; loadPayments() }" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import Pager from '@/components/Pager/Pager.vue'
import './adminTab.css'

// Tab Thanh toán: danh sách giao dịch phân trang + tìm kiếm.
const ui = useUiStore()
const { formatPrice, formatDateTime } = useFormat()

const PAGE_SIZE = 20
const payments        = ref([])
const paymentPage     = ref(1)
const paymentTotal    = ref(0)
const paymentQuery    = ref('')
const loadingPayments = ref(false)

onMounted(loadPayments)

function searchPayments() { paymentPage.value = 1; loadPayments() }
function lastPage(total) { return Math.max(1, Math.ceil(total / PAGE_SIZE)) }

async function loadPayments() {
  loadingPayments.value = true
  try {
    const res = await adminApi.getPayments({ page: paymentPage.value, size: PAGE_SIZE, q: paymentQuery.value || undefined })
    payments.value = res.data.items
    paymentTotal.value = res.data.total
    if (!payments.value.length && paymentPage.value > 1) { paymentPage.value = lastPage(paymentTotal.value); return loadPayments() }
  }
  catch { payments.value = [] }
  finally { loadingPayments.value = false }
}
</script>
