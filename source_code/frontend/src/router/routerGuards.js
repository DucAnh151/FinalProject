import { useAuthStore } from '@/store/modules/auth'

// Trang chủ theo vai trò
function roleHome(auth) {
  if (auth.isAdmin)  return '/admin'
  if (auth.isDriver) return '/driver'
  return '/'  // Customer: LandingView là trang chủ
}

// Guard chỉ là lớp UX — backend vẫn tự kiểm tra quyền bằng JWT
export function setupRouterGuards(router) {
  router.beforeEach((to) => {
    const auth = useAuthStore()

    // Landing page: chỉ redirect ADMIN/DRIVER, customer ở lại LandingView
    if (to.path === '/' && auth.isLoggedIn) {
      if (auth.isAdmin)  return { path: '/admin' }
      if (auth.isDriver) return { path: '/driver' }
    }

    // Trang yêu cầu auth: chưa login → về login
    if (to.meta.requiresAuth && !auth.isLoggedIn) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }

    // Trang chỉ dành cho guest: đã login → về đúng home
    if (to.meta.guestOnly && auth.isLoggedIn) {
      return { path: roleHome(auth) }
    }

    // Trang yêu cầu role cụ thể: sai role → về đúng home của role đó
    if (to.meta.role && auth.user?.role !== to.meta.role) {
      return { path: roleHome(auth) }
    }

    // BR-13 + D-11: role bị chặn khỏi luồng (ADMIN/DRIVER không đặt vé) → về trang chủ theo vai trò
    if (to.meta.disallowRoles?.includes(auth.user?.role)) {
      return { path: roleHome(auth) }
    }
  })
}
