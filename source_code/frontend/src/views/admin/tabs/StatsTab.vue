<template>
  <div class="adm-tab">
    <div class="section-header">
      <span class="section-title">{{ ui.t.admin.stats }}</span>
      <span class="section-sub">{{ ui.t.admin.statsSubtitle }}</span>
    </div>
    <div v-if="loadingStats" class="loading">{{ ui.t.admin.loading }}</div>
    <template v-else>
      <div class="kpi-grid">
        <div class="kpi-card accent">
          <div class="kpi-label">{{ ui.t.admin.revenue }}</div>
          <div class="kpi-value">{{ formatPrice(statsData.summary?.totalRevenue) }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">{{ ui.t.admin.success }}</div>
          <div class="kpi-value">{{ statsData.summary?.successCount || 0 }}</div>
        </div>
        <div class="kpi-card green">
          <div class="kpi-label">{{ ui.t.admin.confirmed }}</div>
          <div class="kpi-value">{{ statsData.summary?.confirmedBookings || 0 }}</div>
        </div>
        <div class="kpi-card red">
          <div class="kpi-label">{{ ui.t.admin.cancelled }}</div>
          <div class="kpi-value">{{ statsData.summary?.cancelledBookings || 0 }}</div>
        </div>
      </div>
      <div class="charts-row">
        <div class="chart-panel wide">
          <div class="chart-title">{{ ui.t.admin.revenueChart }}</div>
          <div v-if="!statsData.revenueByDay?.length" class="chart-empty">{{ ui.t.admin.noRevenue }}</div>
          <div v-else class="bar-chart-wrap">
            <div class="bar-chart">
              <div v-for="(day, idx) in chartDays" :key="idx" class="bar-col"
                :title="`${day.label}: ${formatPrice(day.revenue)} (${day.count} ${ui.t.admin.transactions})`">
                <div class="bar-value-hint" v-if="day.revenue > 0">{{ formatPriceShort(day.revenue) }}</div>
                <div class="bar" :style="{ height: barHeight(day.revenue) + '%' }"
                  :class="{ 'bar-highlight': day.revenue === maxRevenue && day.revenue > 0 }"></div>
                <div class="bar-label">{{ day.label }}</div>
              </div>
            </div>
          </div>
        </div>
        <div class="chart-panel">
          <div class="chart-title">{{ ui.t.admin.bookingStatus }}</div>
          <div class="donut-wrap">
            <svg viewBox="0 0 120 120" class="donut-svg">
              <circle cx="60" cy="60" r="48" fill="none" stroke="var(--tag-bg)" stroke-width="16"/>
              <circle v-for="seg in donutSegments" :key="seg.label" cx="60" cy="60" r="48"
                fill="none" :stroke="seg.color" stroke-width="16"
                :stroke-dasharray="`${seg.dash} ${301.6 - seg.dash}`"
                :stroke-dashoffset="seg.offset" stroke-linecap="butt"/>
              <text x="60" y="56" text-anchor="middle" class="donut-center-num">
                {{ statsData.summary?.totalBookings || 0 }}
              </text>
              <text x="60" y="68" text-anchor="middle" class="donut-center-label">
                {{ ui.t.admin.totalOrders }}
              </text>
            </svg>
            <div class="donut-legend">
              <div v-for="seg in donutSegments" :key="seg.label" class="legend-item">
                <span class="legend-dot" :style="{ background: seg.color }"></span>
                <span>{{ seg.label }}</span>
                <span class="legend-val">{{ seg.count }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div class="top-days-panel" v-if="statsData.revenueByDay?.length">
        <div class="chart-title" style="margin-bottom:0.75rem">{{ ui.t.admin.topDays }}</div>
        <div class="table-wrap">
          <table>
            <thead><tr>
              <th>#</th><th>{{ ui.t.admin.tableCreated }}</th>
              <th>{{ ui.t.admin.revenue }}</th>
              <th>{{ ui.t.admin.transactions }}</th>
              <th>{{ ui.t.admin.avg }}</th>
            </tr></thead>
            <tbody>
              <tr v-for="(day, idx) in topDays" :key="day.day">
                <td class="mono">{{ idx + 1 }}</td>
                <td class="mono">{{ formatDayLabel(day.day) }}</td>
                <td class="mono" style="color:var(--accent);font-weight:600">{{ formatPrice(day.revenue) }}</td>
                <td class="mono">{{ day.count }} {{ ui.t.admin.transactions }}</td>
                <td class="mono">{{ formatPrice(Math.round(day.revenue / day.count)) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useUiStore } from '@/store/modules/ui'
import * as adminApi from '@/domains/pam/admin'
import { useFormat } from '@/composables/useFormat'
import './adminTab.css'

// Tab Thống kê: KPI doanh thu, biểu đồ 14 ngày, donut trạng thái đơn, top ngày.
const props = defineProps({
  active: { type: Boolean, default: false },  // tab đang được chọn → tải lại nếu chưa có dữ liệu
})
const emit = defineEmits(['revenue'])

const ui = useUiStore()
const { formatPrice, formatPriceShort, formatDayLabel } = useFormat()

const statsData    = ref({ revenueByDay: [], summary: {} })
const loadingStats = ref(false)

const chartDays = computed(() => {
  const map = {}
  ;(statsData.value.revenueByDay || []).forEach(d => {
    map[d.day?.toString().substring(0, 10)] = d
  })
  const result = []
  for (let i = 13; i >= 0; i--) {
    const d = new Date()
    d.setDate(d.getDate() - i)
    const key = d.toISOString().substring(0, 10)
    const found = map[key]
    result.push({
      label:   `${d.getDate()}/${d.getMonth() + 1}`,
      revenue: found ? found.revenue : 0,
      count:   found ? found.count : 0,
    })
  }
  return result
})
const maxRevenue = computed(() => Math.max(...chartDays.value.map(d => d.revenue), 1))
function barHeight(rev) { return Math.max((rev / maxRevenue.value) * 100, rev > 0 ? 4 : 0) }

const donutSegments = computed(() => {
  const s = statsData.value.summary || {}
  const total = s.totalBookings || 0
  if (!total) return []
  const items = [
    { label: ui.t.tickets.statusConf, count: s.confirmedBookings || 0, color: '#2d7a4f' },
    { label: ui.t.tickets.statusPend, count: s.pendingBookings   || 0, color: '#f0a500' },
    { label: ui.t.tickets.statusCanc, count: s.cancelledBookings || 0, color: '#c0392b' },
  ]
  const circ = 301.6
  let cumulative = 0
  return items.map(item => {
    const dash = (item.count / total) * circ
    const offset = circ - cumulative + circ * 0.25
    cumulative += dash
    return { ...item, dash, offset }
  })
})

const topDays = computed(() =>
  [...(statsData.value.revenueByDay || [])].sort((a, b) => b.revenue - a.revenue).slice(0, 5)
)

onMounted(loadStats)  // thẻ doanh thu ở đầu trang lấy từ thống kê
watch(() => statsData.value.summary?.totalRevenue, v => emit('revenue', v || 0), { immediate: true })
watch(() => props.active, (on) => {
  if (on && !statsData.value.revenueByDay?.length) loadStats()
})

async function loadStats() {
  loadingStats.value = true
  try { const res = await adminApi.getStats(); statsData.value = res.data }
  catch { statsData.value = { revenueByDay: [], summary: {} } }
  finally { loadingStats.value = false }
}
</script>

<style scoped>
.kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 1rem; margin-bottom: 1.5rem; }
.kpi-card { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.25rem 1.5rem; }
.kpi-card.accent { border-color: var(--accent); background: rgba(232,93,47,0.08); }
.kpi-card.green { border-color: #b8dfc8; background: rgba(45,122,79,0.08); }
.kpi-card.red { border-color: #f5c6c2; background: rgba(192,57,43,0.08); }
.kpi-label { font-size: 0.72rem; font-weight: 600; text-transform: uppercase; letter-spacing: 0.8px; color: var(--muted); margin-bottom: 0.4rem; }
.kpi-value { font-family: 'Bebas Neue', sans-serif; font-size: 1.8rem; color: var(--text); line-height: 1; }
.kpi-card.accent .kpi-value { color: var(--accent); }
.kpi-card.green  .kpi-value { color: #2d7a4f; }
.kpi-card.red    .kpi-value { color: #c0392b; }
.charts-row { display: grid; grid-template-columns: 1fr 280px; gap: 1.5rem; margin-bottom: 1.5rem; }
.chart-panel { background: var(--panel); border: 1.5px solid var(--line); border-radius: 12px; padding: 1.5rem; }
.chart-panel.wide { overflow: hidden; }
.chart-title { font-family: 'Bebas Neue', sans-serif; font-size: 1rem; letter-spacing: 1px; color: var(--muted); margin-bottom: 1rem; }
.chart-empty { color: var(--muted); font-size: 0.85rem; text-align: center; padding: 2rem; }
.bar-chart-wrap { overflow-x: auto; }
.bar-chart { display: flex; align-items: flex-end; gap: 6px; height: 180px; padding-bottom: 28px; min-width: 400px; position: relative; }
.bar-col { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; position: relative; cursor: default; }
.bar-value-hint { font-size: 0.6rem; color: var(--muted); margin-bottom: 2px; white-space: nowrap; }
.bar { width: 100%; max-width: 28px; background: var(--accent); border-radius: 4px 4px 0 0; transition: height 0.4s ease; min-height: 2px; opacity: 0.75; }
.bar.bar-highlight { opacity: 1; background: var(--accent-hover); }
.bar-col:hover .bar { opacity: 1; }
.bar-label { position: absolute; bottom: 0; font-size: 0.6rem; color: var(--muted); text-align: center; white-space: nowrap; }
.donut-wrap { display: flex; flex-direction: column; align-items: center; gap: 1rem; }
.donut-svg { width: 130px; height: 130px; }
.donut-center-num { font-family: 'Bebas Neue', sans-serif; font-size: 22px; fill: var(--text); }
.donut-center-label { font-size: 9px; fill: var(--muted); }
.donut-legend { width: 100%; display: flex; flex-direction: column; gap: 0.5rem; }
.legend-item { display: flex; align-items: center; gap: 0.5rem; font-size: 0.8rem; }
.legend-dot { width: 10px; height: 10px; border-radius: 50%; flex-shrink: 0; }
.legend-val { margin-left: auto; font-weight: 600; color: var(--text); font-family: var(--font-mono, monospace); font-size: 0.78rem; }
.top-days-panel { margin-top: 0.5rem; }
</style>
