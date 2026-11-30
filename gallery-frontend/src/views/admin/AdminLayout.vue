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
.admin { display: flex; gap: 24px; max-width: 1240px; margin: 0 auto; padding: 24px 16px 60px; }
aside { width: 190px; flex-shrink: 0; }
aside h3 { font-size: 16px; margin: 4px 0 14px; color: var(--gallery-accent); letter-spacing: .08em; }
.menu { border-radius: 12px; overflow: hidden; border: 1px solid #e6e0d8; }
.content { flex: 1; min-width: 0; }
</style>