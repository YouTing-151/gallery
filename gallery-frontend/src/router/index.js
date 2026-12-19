import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

// 懒加载页面，路由守卫按登录状态控制访问
// 游客可直接浏览：主页、作品列表/详情、合集、小店；其余页面需要登录
// 订单、地址已整合进「小店」板块（同一个 ShopView，通过标签页切换）
const routes = [
  { path: '/login', component: () => import('../views/LoginView.vue'), meta: { public: true } },
  { path: '/', component: () => import('../views/HomeView.vue'), meta: { public: true } },
  { path: '/works', component: () => import('../views/WorksView.vue'), meta: { public: true } },
  { path: '/works/:id', component: () => import('../views/WorkDetailView.vue'), meta: { public: true } },
  { path: '/collections', component: () => import('../views/CollectionsView.vue'), meta: { public: true } },
  { path: '/collected', component: () => import('../views/CollectedView.vue') },
  { path: '/shop', component: () => import('../views/ShopView.vue'), meta: { public: true } },
  { path: '/orders', component: () => import('../views/ShopView.vue') },
  { path: '/addresses', component: () => import('../views/ShopView.vue') },
  { path: '/service', component: () => import('../views/ServiceView.vue'), meta: { public: true } },
  { path: '/messages', component: () => import('../views/MessagesView.vue') },
  { path: '/feedback', component: () => import('../views/FeedbackView.vue') },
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
      { path: 'reports', component: () => import('../views/admin/AdminReports.vue') },
      { path: 'notices', component: () => import('../views/admin/AdminNotices.vue') }
    ]
  }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) return '/login'
  if (to.path === '/login' && token) return '/'
  // 所有登录身份都可以点赞/收藏并使用「我的收藏」，只有收货地址仍只给普通用户
  if (token) {
    const user = useUserStore()
    if (user.isStaff && to.path === '/addresses') return '/shop'
  }
  return true
})

export default router