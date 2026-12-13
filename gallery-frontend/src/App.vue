<template>
  <header class="nav">
    <div class="nav-inner">
      <router-link to="/" class="brand" data-text="GALLERY">GALLERY</router-link>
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
    <div class="nav-line"></div>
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
/* 内容层压在扫描线覆盖层之上 */
main { position: relative; z-index: 3; }

.nav {
  position: sticky;
  top: 0;
  z-index: 20;
  background: rgba(5, 5, 6, .82);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--gallery-line);
}

.nav-inner {
  max-width: 1180px;
  margin: 0 auto;
  height: 64px;
  padding: 0 20px;
  display: flex;
  align-items: center;
  gap: 32px;
}

/* LOGO：等宽大字 + 低饱和色差错位，只在悬停时出现 */
.brand {
  position: relative;
  font-family: var(--gallery-mono);
  font-size: 20px;
  font-weight: 800;
  letter-spacing: .34em;
  color: #fff;
  padding-left: 12px;
  border-left: 2px solid #fff;
}
.brand:hover {
  text-shadow: 1.5px 0 rgba(0, 255, 255, .55), -1.5px 0 rgba(255, 0, 110, .5);
}

.links { display: flex; gap: 22px; font-size: 13px; min-width: 0; overflow-x: auto;
  scrollbar-width: none; }
.links::-webkit-scrollbar { display: none; }
.links a {
  position: relative;
  white-space: nowrap;
  font-family: var(--gallery-mono);
  letter-spacing: .1em;
  color: #b4b4bb;
  padding: 6px 0;
  transition: color .2s;
}
.links a::after {
  content: "";
  position: absolute;
  left: 0;
  bottom: 0;
  width: 0;
  height: 1px;
  background: #fff;
  transition: width .25s;
}
.links a:hover { color: #fff; }
.links a:hover::after,
.links a.router-link-active::after { width: 100%; }
.links a.router-link-active { color: #fff; }

.right { margin-left: auto; display: flex; align-items: center; gap: 12px; }
.who { font-family: var(--gallery-mono); font-size: 12px; letter-spacing: .08em; color: var(--gallery-dim); }

/* 顶部一条极细的进度感横线 */
.nav-line {
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, .55), transparent);
  opacity: .45;
}

@media (max-width: 900px) {
  .nav-inner { gap: 18px; height: 58px; padding: 0 14px; }
  .brand { font-size: 17px; letter-spacing: .24em; }
  .links { gap: 14px; font-size: 12px; }
  .who { display: none; }
}
</style>