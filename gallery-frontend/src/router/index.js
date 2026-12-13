import { createRouter, createWebHashHistory } from 'vue-router'

// 懒加载页面，路由守卫按登录状态控制访问
const routes = [
  { path: '/login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  { path: '/', component: () => import('../views/HomeView.vue') },
  { path: '/works', component: () => import('../views/WorksView.vue') },
  { path: '/works/:id', component: () => import('../views/WorkDetailView.vue') },
  { path: '/collections', component: () => import('../views/CollectionsView.vue') },
  { path: '/collected', component: () => import('../views/CollectedView.vue') },
  { path: '/shop', component: () => import('../views/ShopView.vue') },
  { path: '/orders', component: () => import('../views/OrdersView.vue') },
  { path: '/addresses', component: () => import('../views/AddressView.vue') },
  {
    path: '/admin',
    component: () => import('../views/admin/AdminLayout.vue'),
    meta: { staff: true },
    children: [
      { path: '', redirect: '/admin/goods' },
      { path: 'users', component: () => import('../views/admin/AdminUsers.vue') },
      { path: 'roles', component: () => import('../views/admin/AdminRoles.vue') },
      { path: 'goods', component: () => import('../views/admin/AdminGoods.vue') },
      { path: 'orders', component: () => import('../views/admin/AdminOrders.vue') },
      { path: 'notices', component: () => import('../views/admin/AdminNotices.vue') }
    ]
  }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) return '/login'
  if (to.path === '/login' && token) return '/'
  return true
})

export default router