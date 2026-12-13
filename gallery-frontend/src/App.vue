<template>
  <header class="nav">
    <div class="nav-inner">
      <router-link to="/" class="brand">听雨画廊</router-link>
      <nav class="links">
        <router-link to="/">主页</router-link>
        <router-link to="/works">作品</router-link>
        <router-link to="/collections">合集</router-link>
        <router-link to="/collected">我的收藏</router-link>
        <router-link to="/shop">小店</router-link>
        <router-link to="/orders">我的订单</router-link>
        <router-link to="/addresses">地址</router-link>
        <router-link v-if="user.isStaff" to="/admin">管理后台</router-link>
      </nav>
      <div class="right">
        <span v-if="user.profile" class="who">
          {{ user.profile.nickname }} · {{ roleLabel }}
        </span>
        <el-button v-if="user.isLogin" size="small" @click="onLogout">退出</el-button>
        <router-link v-else to="/login"><el-button size="small" type="primary">登录</el-button></router-link>
      </div>
    </div>
  </header>
  <main>
    <router-view />
  </main>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from './stores/user'

const user = useUserStore()
const router = useRouter()

const roleLabel = computed(() => ({
  blogger: '博主', admin: '管理员', service: '客服', user: '访客'
}[user.roleCode] || ''))

onMounted(() => { user.loadProfile().catch(() => {}) })

async function onLogout() {
  await user.logout()
  router.push('/login')
}
</script>

<style scoped>
.nav { position: sticky; top: 0; z-index: 10; background: rgba(255,255,255,.92);
  backdrop-filter: blur(8px); border-bottom: 1px solid #e6e0d8; }
.nav-inner { max-width: 1160px; margin: 0 auto; height: 62px; padding: 0 16px;
  display: flex; align-items: center; gap: 28px; }
.brand { font-size: 19px; font-weight: 800; letter-spacing: .12em; color: var(--gallery-accent); }
.links { display: flex; gap: 20px; font-size: 14px; }
.links a:hover { color: var(--gallery-accent); }
.right { margin-left: auto; display: flex; align-items: center; gap: 12px; }
.who { font-size: 13px; color: #8a8278; }
</style>