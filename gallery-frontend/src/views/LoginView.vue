<template>
  <div class="login-wrap">
    <div class="left">
      <h1>听雨画廊</h1>
      <p>一个人的画廊，一群人的目光。<br />在这里浏览作品、收藏灵感，也可以带走一件手作。</p>
      <ul>
        <li>4 种身份，一套权限体系</li>
        <li>作品 · 合集 · 小店 · 打赏</li>
      </ul>
    </div>
    <div class="right card">
      <el-tabs v-model="tab">
        <el-tab-pane label="登录" name="login">
          <div class="roles">
            <div v-for="r in roleOptions" :key="r.code" class="role"
                 :class="{ active: form.role === r.code }" @click="form.role = r.code">
              <strong>{{ r.label }}</strong>
              <span>{{ r.desc }}</span>
            </div>
          </div>
          <el-form :model="form" label-position="top" @submit.prevent>
            <el-form-item label="登录账号">
              <el-input v-model="form.account" placeholder="如 user01" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="form.password" type="password" show-password placeholder="密码" />
            </el-form-item>
            <el-form-item label="验证码">
              <div class="captcha">
                <el-input v-model="captcha.code" placeholder="填写图片中的算式结果" maxlength="3" />
                <img v-if="captcha.image" :src="captcha.image" alt="验证码" class="captcha-img" @click="loadCaptcha" />
                <el-button v-else text @click="loadCaptcha">获取验证码</el-button>
              </div>
            </el-form-item>
          </el-form>
          <el-button type="primary" class="submit" :loading="loading" @click="onLogin">进入画廊</el-button>
          <p class="muted tip">演示账号：blogger01 / admin01 / service01 / user01，密码均为 123456</p>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form :model="reg" label-position="top" @submit.prevent>
            <el-form-item label="登录账号（唯一）">
              <el-input v-model="reg.account" placeholder="字母或数字，4-20 位" />
            </el-form-item>
            <el-form-item label="昵称（可重名）">
              <el-input v-model="reg.nickname" placeholder="展示给别人的名字" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="reg.password" type="password" show-password placeholder="6-20 位" />
            </el-form-item>
            <el-form-item label="验证码">
              <div class="captcha">
                <el-input v-model="captcha.code" placeholder="填写图片中的算式结果" maxlength="3" />
                <img v-if="captcha.image" :src="captcha.image" alt="验证码" class="captcha-img" @click="loadCaptcha" />
                <el-button v-else text @click="loadCaptcha">获取验证码</el-button>
              </div>
            </el-form-item>
          </el-form>
          <el-button class="submit" :loading="loading" @click="onRegister">注册访客账号</el-button>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../stores/user'
import { authApi } from '../api'

const router = useRouter()
const user = useUserStore()
const tab = ref('login')
const loading = ref(false)

// 图形验证码：id + 图片 + 用户填写的答案，答案只在后端保存
const captcha = reactive({ id: '', image: '', code: '' })

async function loadCaptcha() {
  try {
    const res = await authApi.captcha()
    captcha.id = res.data.captchaId
    captcha.image = res.data.image
    captcha.code = ''
  } catch (e) {
    // 提示已由拦截器处理
  }
}

onMounted(loadCaptcha)

// 登录时必须选择身份，后端会比对该账号绑定的角色
const roleOptions = [
  { code: 'user', label: '访客', desc: '浏览、收藏、下单' },
  { code: 'blogger', label: '博主', desc: '管理全部内容' },
  { code: 'admin', label: '管理员', desc: '审核与运营' },
  { code: 'service', label: '客服', desc: '改价发货回复' }
]

const form = reactive({ account: '', password: '', role: 'user' })
const reg = reactive({ account: '', nickname: '', password: '' })

async function onLogin() {
  if (!form.account || !form.password) return ElMessage.warning('请填写账号和密码')
  if (!captcha.code) return ElMessage.warning('请填写验证码')
  loading.value = true
  try {
    await user.login({ ...form, captchaId: captcha.id, captchaCode: captcha.code })
    ElMessage.success('欢迎回来')
    router.push('/')
  } catch (e) {
    // 错误提示已在拦截器里统一处理，验证码一次性失效需重新获取
    loadCaptcha()
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  if (!captcha.code) return ElMessage.warning('请填写验证码')
  loading.value = true
  try {
    await authApi.register({ ...reg, captchaId: captcha.id, captchaCode: captcha.code })
    ElMessage.success('注册成功，请用新账号登录')
    tab.value = 'login'
    form.account = reg.account
    form.password = reg.password
  } catch (e) {
    // 忽略
  } finally {
    loadCaptcha()
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap { display: flex; min-height: calc(100vh - 62px); align-items: center;
  justify-content: center; gap: 60px; padding: 40px 24px; flex-wrap: wrap; }
.left { max-width: 420px; }
.left h1 { font-size: 40px; margin: 0 0 16px; letter-spacing: .18em; color: var(--gallery-accent); }
.left p { line-height: 1.9; color: #6d655c; }
.left ul { padding-left: 18px; color: #8a8278; font-size: 14px; line-height: 2; }
.right { width: 400px; }
.roles { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-bottom: 18px; }
.role { border: 1px solid #e6e0d8; border-radius: 10px; padding: 10px 12px; cursor: pointer;
  transition: .2s; background: #fbfaf8; }
.role.active { border-color: var(--gallery-accent); background: #f6ede4; }
.role strong { display: block; font-size: 14px; }
.role span { font-size: 12px; color: #8a8278; }
.submit { width: 100%; margin-top: 8px; }
.tip { margin-top: 12px; }
.captcha { display: flex; width: 100%; gap: 10px; align-items: center; }
.captcha-img { width: 132px; height: 44px; border: 1px solid #e6e0d8; border-radius: 6px;
  cursor: pointer; background: #f5f7fa; }
</style>