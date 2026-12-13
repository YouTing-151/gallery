<template>
  <div class="admin">
    <aside>
      <h3>管理后台</h3>
      <el-menu :default-active="$route.path" router class="menu">
        <el-menu-item index="/admin/goods">商品管理</el-menu-item>
        <el-menu-item index="/admin/orders">订单管理</el-menu-item>
        <el-menu-item index="/admin/notices">站点通知</el-menu-item>
        <el-menu-item index="/admin/users">用户管理</el-menu-item>
        <el-menu-item index="/admin/roles">角色权限</el-menu-item>
      </el-menu>
    </aside>
    <section class="content">
      <router-view />
    </section>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../../stores/user'

const user = useUserStore()
const router = useRouter()

// 前端再兜一层：非员工身份直接踢回首页，真正的权限由后端 @PreAuthorize 校验
onMounted(async () => {
  if (!user.profile) await user.loadProfile().catch(() => {})
  if (!user.isStaff) {
    ElMessage.warning('当前身份无权进入管理后台')
    router.replace('/')
  }
})
</script>

<style scoped>
.admin { position: relative; z-index: 3; display: flex; gap: 24px; max-width: 1240px;
  margin: 0 auto; padding: 28px 20px 60px; }
aside { width: 190px; flex-shrink: 0; }
aside h3 { margin: 4px 0 14px; font-family: var(--gallery-mono); font-size: 13px;
  letter-spacing: .22em; color: #fff; text-transform: uppercase; }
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