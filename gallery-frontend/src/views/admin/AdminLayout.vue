<template>
  <div class="admin">
    <aside>
      <h3>{{ panelTitle }}</h3>
      <p class="panel-sub">{{ panelSub }}</p>
      <el-menu :default-active="$route.path" router class="menu">
        <el-menu-item v-if="can('goods')" index="/admin/goods">商品管理</el-menu-item>
        <el-menu-item v-if="can('orders')" index="/admin/orders">订单管理</el-menu-item>
        <el-menu-item v-if="can('reports')" index="/admin/reports">举报处理</el-menu-item>
        <el-menu-item v-if="can('notices')" index="/admin/notices">站点通知</el-menu-item>
        <el-menu-item v-if="can('users')" index="/admin/users">用户管理</el-menu-item>
        <el-menu-item v-if="can('roles')" index="/admin/roles">角色权限</el-menu-item>
      </el-menu>
    </aside>
    <section class="content">
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../stores/user'

const user = useUserStore()
const router = useRouter()
const route = useRoute()

// 不同身份看到的菜单不同：按当前账号的权限清单决定
const perms = computed(() => user.profile?.permissions || [])
const has = (...codes) => codes.some((c) => perms.value.includes(c))
const can = (key) => ({
  goods: has('goods:create', 'goods:update', 'goods:status', 'goods:stock'),
  orders: has('order:list'),
  reports: has('report:list'),
  notices: has('notice:create', 'notice:delete'),
  users: has('user:list'),
  roles: has('role:list')
}[key])

// 后台标题按身份区分：博主 / 管理员 / 客服 看到的工作台名字不同
const panelTitle = computed(() => ({
  blogger: '博主后台', admin: '管理后台', service: '客服后台'
}[user.roleCode] || '管理后台'))
const panelSub = computed(() => ({
  blogger: '全站管理 · 账号 / 角色 / 内容 / 举报',
  admin: '日常运营 · 用户 / 商品 / 订单 / 举报',
  service: '订单发货 · 商品库存 · 评价维护'
}[user.roleCode] || ''))

const firstPath = computed(() => {
  const order = ['goods', 'orders', 'reports', 'notices', 'users', 'roles']
  const found = order.map((k) => '/admin/' + k).find((p) => can(p.split('/').pop()))
  return found || '/'
})

const pathKey = { '/admin/goods': 'goods', '/admin/orders': 'orders', '/admin/reports': 'reports',
  '/admin/notices': 'notices', '/admin/users': 'users', '/admin/roles': 'roles' }

// 前端再兜一层：非员工身份直接踢回首页，真正的权限由后端 @PreAuthorize 校验
onMounted(async () => {
  if (!user.profile) await user.loadProfile().catch(() => {})
  if (!user.isStaff) {
    ElMessage.warning('当前身份无权进入管理后台')
    router.replace('/')
    return
  }
  // 默认进入自己有权访问的第一个菜单，避免落到没权限的页面
  const key = pathKey[route.path]
  if (route.path === '/admin' || (key && !can(key))) {
    router.replace(firstPath.value)
  }
})
</script>

<style scoped>
.admin { position: relative; z-index: 3; display: flex; gap: 24px; max-width: 1240px;
  margin: 0 auto; padding: 28px 20px 60px; }
aside { width: 190px; flex-shrink: 0; }
aside h3 { margin: 4px 0 4px; font-family: var(--gallery-mono); font-size: 13px;
  letter-spacing: .22em; color: #fff; text-transform: uppercase; }
.panel-sub { margin: 0 0 14px; font-size: 11px; line-height: 1.7; color: var(--gallery-dim); }
.menu { border: 1px solid var(--gallery-line); background: transparent; }
.menu :deep(.el-menu-item) {
  font-family: var(--gallery-mono); font-size: 13px; letter-spacing: .08em;
  border-bottom: 1px solid rgba(255, 255, 255, .07); height: 46px;
}
.menu :deep(.el-menu-item.is-active) {
  background: #f2f2f3; color: #060607; font-weight: 700;
}
.menu :deep(.el-menu-item:hover) { background: rgba(255, 255, 255, .06); }
.content { flex: 1; min-width: 0; }
</style>