<template>
  <header v-if="!isLogin" class="nav">
    <div class="nav-inner">
      <router-link to="/" class="brand" data-text="GALLERY">GALLERY</router-link>
      <nav class="links">
        <router-link to="/">主页</router-link>
        <router-link to="/works">作品</router-link>
        <router-link to="/collections">合集</router-link>
        <router-link v-if="user.isLogin" to="/collected">我的收藏</router-link>
        <router-link v-if="user.isLogin && (!user.isStaff || user.roleCode === 'blogger')" to="/messages">私信</router-link>
        <router-link v-if="user.isLogin" to="/feedback" class="feedback-link">
          反馈中心<span v-if="user.unreadCount > 0" class="nav-badge">{{ user.unreadCount > 99 ? '99+' : user.unreadCount }}</span>
        </router-link>
        <router-link to="/shop">小店</router-link>
        <router-link v-if="user.isStaff" to="/admin">{{ adminLabel }}</router-link>
      </nav>
      <div class="right">
        <!-- 已登录：头像 + 昵称/身份（点击改昵称）+ 退出 -->
        <template v-if="user.isLogin">
          <span class="account editable" title="点击修改昵称 / 头像" @click="openProfileDialog">
            <span class="avatar">
              <img v-if="user.profile?.avatar" :src="user.profile.avatar" alt="" />
              <span v-else>{{ initial }}</span>
            </span>
            <span class="who">{{ user.profile?.nickname || '用户' }} · {{ roleLabel }}</span>
          </span>
          <el-button size="small" @click="onLogout">退出</el-button>
        </template>
        <!-- 未登录：以访客身份浏览，点击头像/名字去登录 -->
        <router-link v-else to="/login" class="account guest">
          <span class="avatar"><span>访</span></span>
          <span class="who">访客 · 点击登录</span>
        </router-link>
      </div>
    </div>
    <div class="nav-line"></div>
  </header>
  <main>
    <router-view />
  </main>

  <!-- 悬浮售后/客服入口：文字随身份变化 -->
  <router-link v-if="!isLogin" to="/service" class="service-fab" title="客服中心">
    <span class="service-dot"></span>{{ fabLabel }}
  </router-link>

  <!-- 修改自己的昵称与头像：所有已登录身份都可用 -->
  <el-dialog v-model="nickVisible" title="个人资料" width="400px">
    <div class="avatar-editor">
      <span class="avatar big">
        <img v-if="user.profile?.avatar" :src="user.profile.avatar" alt="" />
        <span v-else>{{ initial }}</span>
      </span>
      <div class="avatar-actions">
        <el-button size="small" :loading="avatarUploading" @click="avatarInput?.click()">
          {{ user.profile?.avatar ? '更换头像' : '上传头像' }}
        </el-button>
        <p class="muted avatar-tip">不设置时默认显示昵称第一个字；支持 jpg/png/gif/webp，不超过 5MB</p>
        <input ref="avatarInput" type="file" accept="image/jpeg,image/png,image/gif,image/webp"
               style="display: none" @change="onAvatarPick" />
      </div>
    </div>
    <el-form label-width="70px" @submit.prevent>
      <el-form-item label="我的ID">
        <span class="my-code">{{ user.profile?.userCode || '—' }}</span>
        <span class="muted code-tip">昵称可重名，别人凭这个ID私信你</span>
      </el-form-item>
      <el-form-item label="新昵称">
        <el-input v-model="nickDraft" maxlength="20" show-word-limit placeholder="2-20 个字"
                  @keyup.enter="saveNick" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="nickVisible = false">取消</el-button>
      <el-button type="primary" :loading="nickSaving" @click="saveNick">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi } from './api'
import { useUserStore } from './stores/user'

const user = useUserStore()
const router = useRouter()
const route = useRoute()

// 登录页不显示顶部导航栏
const isLogin = computed(() => route.path === '/login')

const roleLabel = computed(() => ({
  blogger: '博主', admin: '管理员', service: '客服', user: '用户'
}[user.roleCode] || (user.isLogin ? '用户' : '访客')))

// 管理入口与悬浮按钮按身份区分叫法（路由相同，内容按权限展示）
const adminLabel = computed(() => ({
  blogger: '博主后台', admin: '管理后台', service: '客服后台'
}[user.roleCode] || '管理后台'))
const fabLabel = computed(() => ({
  blogger: '客服与私信', admin: '客服中心', service: '客服工作台', user: '联系客服'
}[user.roleCode] || '联系客服'))

// 头像缺省时用昵称首字
const initial = computed(() => (user.profile?.nickname || user.profile?.account || 'U').slice(0, 1).toUpperCase())

let unreadTimer = null
let profileTimer = null
function refreshProfileIfVisible() {
  if (user.isLogin && localStorage.getItem('token') && document.visibilityState === 'visible') {
    user.loadProfile().catch(() => {})
  }
}
onMounted(() => {
  user.loadProfile().catch(() => {})
  if (user.isLogin) user.loadUnread()
  unreadTimer = setInterval(() => { if (user.isLogin) user.loadUnread() }, 30000)
  // 角色权限被博主修改后，已登录用户无需重新登录也能自动拿到新权限
  profileTimer = setInterval(refreshProfileIfVisible, 10000)
  window.addEventListener('focus', refreshProfileIfVisible)
  document.addEventListener('visibilitychange', refreshProfileIfVisible)
})
onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
  if (profileTimer) clearInterval(profileTimer)
  window.removeEventListener('focus', refreshProfileIfVisible)
  document.removeEventListener('visibilitychange', refreshProfileIfVisible)
})
watch(() => user.isLogin, (loggedIn) => {
  if (loggedIn) user.loadUnread()
  else user.unreadCount = 0
})
// 切换页面时也刷新一次权限清单，菜单和按钮按最新权限渲染
watch(() => route.path, () => {
  if (user.isLogin && localStorage.getItem('token')) user.loadProfile().catch(() => {})
})

const nickVisible = ref(false)
const nickDraft = ref('')
const nickSaving = ref(false)
const avatarInput = ref(null)
const avatarUploading = ref(false)

function openProfileDialog() {
  nickDraft.value = user.profile?.nickname || ''
  nickVisible.value = true
}

// 选择图片后立即上传并替换头像
async function onAvatarPick(e) {
  const file = e.target.files?.[0]
  e.target.value = '' // 允许重复选择同一文件
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    return
  }
  avatarUploading.value = true
  try {
    const res = await authApi.uploadAvatar(file)
    user.profile = res.data
    ElMessage.success('头像已更新')
  } catch (err) { /* 拦截器已提示 */ } finally {
    avatarUploading.value = false
  }
}

async function saveNick() {
  const name = nickDraft.value.trim()
  if (name.length < 2 || name.length > 20) {
    ElMessage.warning('昵称长度需在 2-20 位之间')
    return
  }
  nickSaving.value = true
  try {
    const res = await authApi.updateNickname(name)
    user.profile = res.data
    ElMessage.success('昵称已修改')
    nickVisible.value = false
  } catch (e) { /* 拦截器已提示 */ } finally {
    nickSaving.value = false
  }
}

async function onLogout() {
  await user.logout()
  router.push('/login')
}
</script>

<style scoped>
/* 内容层压在扫描线覆盖层之上 */
main { position: relative; z-index: 3; }
.my-code { font-family: var(--gallery-mono); font-size: 13px; letter-spacing: .08em; color: #fff; }
.code-tip { margin-left: 10px; font-size: 11px; }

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
  font-family: var(--font-art);
  font-size: 20px;
  font-weight: 900;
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
.feedback-link { display: inline-flex; align-items: center; gap: 6px; }
.nav-badge {
  min-width: 16px; height: 16px; padding: 0 4px; display: inline-grid; place-items: center;
  background: #fff; color: #000; font-size: 10px; font-weight: 800; letter-spacing: 0;
  border-radius: 8px; line-height: 1;
}

.right { margin-left: auto; display: flex; align-items: center; gap: 12px; }
.account { display: flex; align-items: center; gap: 10px; }
.account.editable { cursor: pointer; }
.account.editable:hover .who { color: #fff; }
.account.editable:hover .avatar { border-color: #fff; }
.account.guest { cursor: pointer; color: var(--gallery-dim); }
.account.guest:hover .who { color: #fff; }
.account.guest:hover .avatar { border-color: #fff; }
.avatar {
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, .35);
  background: #141416;
  overflow: hidden;
  font-family: var(--gallery-mono);
  font-size: 12px;
  color: #fff;
  flex-shrink: 0;
}
.avatar img { width: 100%; height: 100%; object-fit: cover; }
.who { font-family: var(--gallery-mono); font-size: 12px; letter-spacing: .08em; color: var(--gallery-dim);
  white-space: nowrap; }

/* 顶部一条极细的进度感横线 */
.nav-line {
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, .55), transparent);
  opacity: .45;
}

/* 悬浮客服入口 */
.service-fab {
  position: fixed;
  right: 22px;
  bottom: 26px;
  z-index: 30;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  font-family: var(--gallery-mono);
  font-size: 12px;
  letter-spacing: .12em;
  color: #fff;
  background: rgba(8, 8, 10, .88);
  border: 1px solid rgba(255, 255, 255, .45);
  backdrop-filter: blur(8px);
  transition: border-color .2s, box-shadow .2s;
}
.service-fab:hover { border-color: #fff; box-shadow: 0 0 18px rgba(255, 255, 255, .18); }
.service-dot { width: 6px; height: 6px; background: #fff; border-radius: 50%;
  box-shadow: 0 0 8px rgba(255, 255, 255, .9); }

/* 头像编辑 */
.avatar-editor { display: flex; gap: 16px; align-items: center; margin-bottom: 18px; }
.avatar.big { width: 64px; height: 64px; font-size: 24px; }
.avatar-actions { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; }
.avatar-tip { margin: 0; font-size: 11px; line-height: 1.6; }

@media (max-width: 900px) {
  .nav-inner { gap: 18px; height: 58px; padding: 0 14px; }
  .brand { font-size: 17px; letter-spacing: .24em; }
  .links { gap: 14px; font-size: 12px; }
  .who { display: none; }
}
</style>