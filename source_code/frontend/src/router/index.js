import { createRouter, createWebHistory } from 'vue-router'
import { setupRouterGuards } from './routerGuards'

const routes = [
  {
    path: '/',
    component: () => import('@/views/home/LandingView.vue'),
    meta: { guestOrAuth: true }
  },
  {
    path: '/home',
    redirect: '/'  // LandingView là trang chủ thống nhất
  },
  {
    path: '/login',
    component: () => import('@/views/user/LoginView.vue'),
    meta: { guestOnly: true }
  },
  {
    path: '/register',
    component: () => import('@/views/user/RegisterView.vue'),
    meta: { guestOnly: true }
  },
  {
    path: '/search',
    component: () => import('@/views/booking/SearchView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/trips/:id/seats',
    component: () => import('@/views/booking/SeatMapView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/booking',
    component: () => import('@/views/booking/BookingView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/payment',
    component: () => import('@/views/booking/PaymentView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/my-tickets',
    component: () => import('@/views/user/MyTicketsView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/driver',
    component: () => import('@/views/driver/DriverView.vue'),
    meta: { requiresAuth: true, role: 'DRIVER' }
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminView.vue'),
    meta: { requiresAuth: true, role: 'ADMIN' }
  },
  {
    path: '/complaints',
    component: () => import('@/views/user/MyComplaintsView.vue'),
    meta: { requiresAuth: true, disallowRoles: ['ADMIN', 'DRIVER'] }
  },
  {
    path: '/quy-dinh',
    component: () => import('@/views/home/PolicyView.vue'),
    meta: { guestOrAuth: true }
  },
  {
    path: '/settings',
    component: () => import('@/views/user/SettingsView.vue'),
    meta: { requiresAuth: true }
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

setupRouterGuards(router)

export default router
