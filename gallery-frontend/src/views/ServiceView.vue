<template>
  <div class="page">
    <div class="svc-head">
      <h2 class="section-title">{{ pageTitle }}</h2>
      <p class="muted svc-sub">{{ pageSub }}</p>
    </div>

    <!-- 一、未登录：提示登录或看常见问题 -->
    <div v-if="!user.isLogin" class="card service-card">
      <div class="svc-row">
        <div class="svc-badge">客服</div>
        <div class="svc-info">
          <h3>客服小助手</h3>
          <p class="muted">负责：订单发货 · 商品价格库存 · 售后咨询</p>
          <p class="muted">登录后即可直接给客服留言，客服或博主看到后会在会话里回复你</p>
        </div>
        <div class="svc-ops">
          <el-button type="primary" @click="$router.push('/login')">登录后联系客服</el-button>
        </div>
      </div>
    </div>

    <!-- 二、普通用户：和客服一对一售后会话 -->
    <div v-else-if="!user.isStaff" class="card chat-card">
      <div class="chat-head">
        <div class="svc-badge">客服</div>
        <div class="svc-info">
          <h3>售后咨询 · 客服小助手</h3>
          <p class="muted">订单、发货、退款等问题都可以直接留言，客服和博主都能看到并回复</p>
        </div>
        <el-button size="small" :loading="loading" @click="loadMyChat">刷新</el-button>
      </div>
      <div ref="userMsgBox" class="msg-box">
        <div v-if="!myMessages.length" class="empty">还没有消息，写下你的问题吧（例如：订单什么时候发货？）</div>
        <div v-for="m in myMessages" :key="m.id" :class="['msg', m.mine ? 'mine' : 'other']">
          <div class="msg-who">{{ m.mine ? '我' : (m.fromNickname || '客服') }} · {{ fmt(m.createTime) }}</div>
          <div class="msg-bubble">{{ m.content }}</div>
        </div>
      </div>
      <div class="sender">
        <el-input v-model="draft" type="textarea" :rows="2" maxlength="500" show-word-limit
                  placeholder="输入你的售后问题…" @keyup.enter.exact.prevent="sendUser" />
        <el-button type="primary" :loading="sending" @click="sendUser">发送</el-button>
      </div>
    </div>

    <!-- 三、客服 / 博主 / 管理员：各自的工作台 -->
    <template v-else>
      <div class="card workbench-strip">
        <div>
          <strong>{{ roleLabel }}工作台</strong>
          <p class="muted">{{ staffHint }}</p>
        </div>
        <div class="wb-ops">
          <el-button v-if="can('order:list')" size="small" @click="$router.push('/admin/orders')">订单管理</el-button>
          <el-button v-if="user.roleCode === 'blogger'" size="small" @click="$router.push('/messages')">我的私信</el-button>
        </div>
      </div>
      <el-tabs v-model="staffTab" class="staff-tabs" @tab-change="onStaffTab">
        <el-tab-pane v-if="can('message:service')" label="售后咨询" name="service">
          <div class="staff-panel">
            <aside class="conv-list">
              <div v-if="!serviceConvs.length" class="empty small">暂无用户咨询</div>
              <div v-for="c in serviceConvs" :key="'s' + c.id"
                   :class="['conv', { active: active?.kind === 'service' && active.id === c.id }]"
                   @click="openConv('service', c)">
                <span class="c-avatar">
                  <img v-if="c.userAAvatar" :src="c.userAAvatar" alt="" />
                  <span v-else>{{ (c.userANickname || '用').slice(0, 1).toUpperCase() }}</span>
                </span>
                <div class="c-main">
                  <div class="c-top">
                    <strong>{{ c.userANickname || '用户' }}</strong>
                    <span class="muted c-time">{{ fmt(c.lastTime) }}</span>
                  </div>
                  <div class="c-last muted">{{ c.lastMessage || '（暂无消息）' }}</div>
                </div>
                <span v-if="c.unread > 0" class="badge">{{ c.unread }}</span>
              </div>
            </aside>
            <section class="chat-main">
              <template v-if="active?.kind === 'service'">
                <div class="chat-title">与「{{ active.raw.userANickname || '用户' }}」的售后会话</div>
                <div ref="staffMsgBox" class="msg-box">
                  <div v-if="!staffMessages.length" class="empty">还没有消息</div>
                  <div v-for="m in staffMessages" :key="m.id" :class="['msg', m.mine ? 'mine' : 'other']">
                    <div class="msg-who">{{ m.mine ? '我（' + roleLabel + '）' : (m.fromNickname || '用户') }} · {{ fmt(m.createTime) }}</div>
                    <div class="msg-bubble">{{ m.content }}</div>
                  </div>
                </div>
                <div class="sender">
                  <el-input v-model="draft" type="textarea" :rows="2" maxlength="500" show-word-limit
                            placeholder="回复用户…" @keyup.enter.exact.prevent="sendStaff" />
                  <el-button type="primary" :loading="sending" @click="sendStaff">回复</el-button>
                </div>
              </template>
              <div v-else class="empty">从左侧选择一个用户会话查看并回复</div>
            </section>
          </div>
        </el-tab-pane>

        <el-tab-pane v-if="can('message:private')" label="用户私信" name="private">
          <p class="muted tip">这里是普通用户之间互相发的私信，博主可查看（只读，不能发言）；如果用户是直接私信你的，可去顶部「私信」里回复</p>
          <div class="staff-panel">
            <aside class="conv-list">
              <div v-if="!privateConvs.length" class="empty small">暂无用户私信</div>
              <div v-for="c in privateConvs" :key="'p' + c.id"
                   :class="['conv', { active: active?.kind === 'private' && active.id === c.id }]"
                   @click="openConv('private', c)">
                <div class="c-main">
                  <div class="c-top">
                    <strong>{{ c.userANickname || '用户' }} ⇄ {{ c.userBNickname || '用户' }}</strong>
                    <span class="muted c-time">{{ fmt(c.lastTime) }}</span>
                  </div>
                  <div class="c-last muted">{{ c.lastMessage || '（暂无消息）' }}</div>
                </div>
              </div>
            </aside>
            <section class="chat-main">
              <template v-if="active?.kind === 'private'">
                <div class="chat-title">
                  {{ active.raw.userANickname }} ⇄ {{ active.raw.userBNickname }} 的私信
                  <span class="muted">（只读）</span>
                </div>
                <div ref="staffMsgBox" class="msg-box readonly">
                  <div v-if="!staffMessages.length" class="empty">还没有消息</div>
                  <div v-for="m in staffMessages" :key="m.id" class="msg other">
                    <div class="msg-who">{{ m.fromNickname || '用户' }} · {{ fmt(m.createTime) }}</div>
                    <div class="msg-bubble">{{ m.content }}</div>
                  </div>
                </div>
              </template>
              <div v-else class="empty">从左侧选择一段用户私信查看</div>
            </section>
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>

    <div class="card faq">
      <h3 class="sub-title">{{ faqTitle }}</h3>
      <el-collapse v-model="openFaq">
        <el-collapse-item v-for="(f, i) in faqList" :key="i" :title="f.q" :name="String(i)">{{ f.a }}</el-collapse-item>
      </el-collapse>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { messageApi } from '../api'
import { useUserStore } from '../stores/user'

const user = useUserStore()
const perms = computed(() => user.profile?.permissions || [])
const can = (p) => perms.value.includes(p)
const roleLabel = computed(() => ({ blogger: '博主', admin: '管理员', service: '客服' }[user.roleCode] || '工作人员'))

// ---------- 每个身份不同的标题、提示与帮助内容 ----------
const pageTitle = computed(() => {
  if (!user.isLogin) return '客服中心'
  return { user: '联系客服', service: '客服工作台', admin: '客服中心 · 管理员', blogger: '博主中心 · 客服与私信' }[user.roleCode] || '客服中心'
})
const pageSub = computed(() => {
  if (!user.isLogin) return '登录后可以直接给客服留言；也可以先看看下面的常见问题'
  return {
    user: '订单、发货、退款等售后问题直接在这里给客服留言',
    service: '客服身份：处理用户的售后咨询，查看并回复用户会话',
    admin: '管理员身份：协助处理售后咨询；用户、角色、商品、订单在后台管理',
    blogger: '博主身份：查看并回复售后咨询，也可以只读查看用户之间的私信'
  }[user.roleCode] || ''
})
const staffHint = computed(() => ({
  service: '售后咨询默认全部展示，回复后用户刷新即可看到；发货请去「订单管理」。',
  admin: '可查看并回复用户售后咨询；账号与角色管理请使用「管理后台」。',
  blogger: '「售后咨询」可回复用户；「用户私信」可只读监督用户之间的聊天。用户直接发给你的私信请到顶部「私信」里回复。'
}[user.roleCode] || ''))
const faqTitle = computed(() => ({
  service: '客服操作指引', admin: '管理员指引', blogger: '博主指引'
}[user.roleCode] || '常见问题'))
const faqList = computed(() => {
  const r = user.roleCode
  if (user.isLogin && r === 'service') return [
    { q: '用户咨询在哪里看？', a: '进入本页「客服工作台」，左侧列出所有向你留言的用户会话，带红点的是有未读消息的，点击即可查看并回复。' },
    { q: '订单可以做什么操作？', a: '「订单管理」里：待付款订单可「关闭订单」（库存回补）；已付款订单可「发货」或直接「退款」；已发货订单可「退货退款」。退款后状态变为「已退款」，库存自动回补。' },
    { q: '商品价格、库存怎么改？', a: '「客服后台」→「商品管理」可以上下架、改库存和价格。' },
    { q: '能看用户之间的私信吗？', a: '不能。用户私信仅博主可见；客服只处理售后会话。' }
  ]
  if (user.isLogin && r === 'admin') return [
    { q: '管理员能做什么？', a: '管理后台可管理用户账号（新增/编辑/重置密码/封禁）、角色权限、商品、订单、通知和举报处理；客服中心可查看并回复售后咨询。' },
    { q: '举报在哪里处理？', a: '「管理后台」→「举报处理」，可删除被举报评论、封禁被举报用户或驳回举报。' },
    { q: '博主账号也能被管理员管理吗？', a: '不能。管理员只能管理用户账号，博主、客服及其它管理员由博主管理。' }
  ]
  if (user.isLogin && r === 'blogger') return [
    { q: '用户发给我的私信在哪里回复？', a: '顶部导航「私信」里会列出用户直接发给你的会话，可直接回复；本页「用户私信」标签只读展示所有用户之间的私信。' },
    { q: '售后咨询和私信有什么区别？', a: '售后咨询是用户点「联系客服」发起的，客服、管理员和你都能看到并回复；私信是点对点聊天。' },
    { q: '博主后台能做什么？', a: '「博主后台」拥有全部权限：账号与角色（可增删管理员/客服/用户、重置密码）、商品、订单、举报、通知。' }
  ]
  if (user.isLogin) return [
    { q: '下单后在哪里看订单、怎么找客服发货？', a: '进入「小店」→「我的订单」即可查看订单状态，刚下的单会立即显示在最上面并可当场支付。客服看到已支付订单后会发货，收到货后点「确认收货」完成。' },
    { q: '售后问题怎么联系客服？', a: '就在本页对话框留言即可，客服和博主都能看到并回复；顶部导航「私信」里也能找到你和客服的对话记录。' },
    { q: '怎么私信其他用户或博主？', a: '顶部导航「私信」→「发起私信」搜索昵称（普通用户和博主都能搜到）；在作品评论区对方评论下点「私信TA」也能直接开聊。' },
    { q: '待支付的订单不想要了怎么办？', a: '在「我的订单」里找到状态为「待支付」的订单，点「取消」即可，库存会自动回补。' },
    { q: '遇到垃圾评论、辱骂或不良用户怎么办？', a: '在作品详情页每条评论下方有「举报评论」和「举报该用户」按钮，提交后由博主和管理员处理。' }
  ]
  return [
    { q: '不登录能做什么？', a: '可以浏览主页、作品、合集和小店，也可以看作品评论。点赞、收藏、评论、下单、打赏、私信、联系客服需要登录。' },
    { q: '怎么登录或注册？', a: '点右上角「访客 · 点击登录」进入登录页，选择身份并输入账号密码；没有账号可以切换到注册。' }
  ]
})

const openFaq = ref(['2'])
const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

// ---------- 普通用户：我的售后会话 ----------
const myConvId = ref(null)
const myMessages = ref([])
const draft = ref('')
const sending = ref(false)
const loading = ref(false)
const userMsgBox = ref(null)

async function scrollToBottom(box) {
  await nextTick()
  if (box?.value) box.value.scrollTop = box.value.scrollHeight
}

async function loadMyChat() {
  loading.value = true
  try {
    if (!myConvId.value) myConvId.value = await messageApi.startService().then((r) => r.data)
    const res = await messageApi.messages(myConvId.value)
    myMessages.value = res.data?.list || []
    await scrollToBottom(userMsgBox)
  } catch (e) { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}

async function refreshMyChat() {
  if (!myConvId.value) return
  try {
    const res = await messageApi.messages(myConvId.value)
    const list = res.data?.list || []
    const changed = list.length !== myMessages.value.length
      || list.some((m, i) => m.id !== myMessages.value[i]?.id || m.content !== myMessages.value[i]?.content)
    if (changed) {
      myMessages.value = list
      await scrollToBottom(userMsgBox)
    }
  } catch (e) { /* 轮询失败保持当前界面 */ }
}

async function sendUser() {
  const content = draft.value.trim()
  if (!content) return ElMessage.warning('请输入要发送的内容')
  sending.value = true
  try {
    await messageApi.send(myConvId.value, content)
    draft.value = ''
    await loadMyChat()
  } catch (e) { /* 拦截器已提示 */ } finally { sending.value = false }
}

// ---------- 客服 / 博主 / 管理员：后台会话 ----------
const staffTab = ref('service')
const serviceConvs = ref([])
const privateConvs = ref([])
const active = ref(null) // { kind: 'service' | 'private', id, raw }
const staffMessages = ref([])
const staffMsgBox = ref(null)

const activeConvRaw = computed(() => active.value?.raw || {})

async function loadServiceConvs(silent = false) {
  try {
    const res = await messageApi.adminService({ page: 1, size: 100 })
    serviceConvs.value = res.data?.list || []
  } catch (e) { if (!silent) serviceConvs.value = [] }
}

async function loadPrivateConvs(silent = false) {
  if (!can('message:private')) return
  try {
    const res = await messageApi.adminPrivate({ page: 1, size: 100 })
    privateConvs.value = res.data?.list || []
  } catch (e) { if (!silent) privateConvs.value = [] }
}

async function refreshStaffMessages() {
  if (!active.value) return
  try {
    const res = await messageApi.messages(active.value.id)
    const list = res.data?.list || []
    const changed = list.length !== staffMessages.value.length
      || list.some((m, i) => m.id !== staffMessages.value[i]?.id || m.content !== staffMessages.value[i]?.content)
    if (changed) {
      staffMessages.value = list
      await scrollToBottom(staffMsgBox)
    }
  } catch (e) { /* 轮询失败保持当前界面 */ }
}

async function openConv(kind, conv) {
  active.value = { kind, id: conv.id, raw: conv }
  staffMessages.value = []
  try {
    const res = await messageApi.messages(conv.id)
    staffMessages.value = res.data?.list || []
    if (kind === 'service') conv.unread = 0
    await scrollToBottom(staffMsgBox)
  } catch (e) { staffMessages.value = [] }
}

async function sendStaff() {
  const content = draft.value.trim()
  if (!content) return ElMessage.warning('请输入回复内容')
  sending.value = true
  try {
    await messageApi.send(active.value.id, content)
    draft.value = ''
    await openConv('service', active.value.raw)
    await loadServiceConvs()
  } catch (e) { /* 拦截器已提示 */ } finally { sending.value = false }
}

function onStaffTab() {
  active.value = null
  staffMessages.value = []
  draft.value = ''
  if (staffTab.value === 'service') loadServiceConvs()
  else loadPrivateConvs()
}

let pollTimer = null
let polling = false

async function poll() {
  if (polling || sending.value || document.hidden || !user.isLogin) return
  polling = true
  try {
    if (!user.isStaff) {
      await refreshMyChat()
    } else if (staffTab.value === 'service' && can('message:service')) {
      await loadServiceConvs(true)
      if (active.value?.kind === 'service') {
        const current = serviceConvs.value.find((c) => c.id === active.value.id)
        if (current) {
          current.unread = 0
          active.value = { kind: 'service', id: current.id, raw: current }
        }
        await refreshStaffMessages()
      }
    } else if (staffTab.value === 'private' && can('message:private')) {
      await loadPrivateConvs(true)
      if (active.value?.kind === 'private') {
        const current = privateConvs.value.find((c) => c.id === active.value.id)
        if (current) active.value = { kind: 'private', id: current.id, raw: current }
        await refreshStaffMessages()
      }
    }
    await user.loadUnread()
  } catch (e) { /* 轮询失败保持当前界面 */ } finally { polling = false }
}

onMounted(async () => {
  if (!user.isLogin) return
  if (!user.profile) await user.loadProfile().catch(() => {})
  if (!user.isStaff) {
    await loadMyChat()
  } else {
    if (!can('message:service') && can('message:private')) staffTab.value = 'private'
    if (staffTab.value === 'service') await loadServiceConvs()
    else await loadPrivateConvs()
  }
  pollTimer = setInterval(poll, 3000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.service-card { padding: 22px 24px; margin-bottom: 20px; }
.svc-row { display: flex; align-items: center; gap: 18px; flex-wrap: wrap; }
.svc-badge { width: 54px; height: 54px; flex-shrink: 0; display: grid; place-items: center;
  border: 1px solid rgba(255, 255, 255, .45); background: #141416;
  font-family: var(--gallery-mono); font-size: 13px; letter-spacing: .12em; color: #fff; }
.svc-info { flex: 1; min-width: 200px; }
.svc-info h3 { margin: 0 0 6px; font-size: 16px; letter-spacing: .06em; color: #fff; }
.svc-info p { margin: 2px 0; }
.svc-ops { display: flex; gap: 10px; }

/* 用户聊天卡片 */
.chat-card { padding: 18px 20px; margin-bottom: 20px; }
.chat-head { display: flex; align-items: center; gap: 14px; margin-bottom: 14px; }
.msg-box { height: 320px; overflow-y: auto; padding: 12px; border: 1px solid var(--gallery-line);
  background: rgba(255, 255, 255, .02); display: flex; flex-direction: column; gap: 10px; }
.msg-box.readonly { height: 380px; }
.msg { max-width: 78%; align-self: flex-start; }
.msg.mine { align-self: flex-end; text-align: right; }
.msg-who { font-family: var(--gallery-mono); font-size: 10px; letter-spacing: .06em;
  color: var(--gallery-dim); margin-bottom: 4px; }
.msg-bubble { display: inline-block; padding: 8px 12px; font-size: 13px; line-height: 1.7;
  background: rgba(255, 255, 255, .07); border: 1px solid var(--gallery-line);
  white-space: pre-wrap; word-break: break-word; text-align: left; }
.msg.mine .msg-bubble { background: #f2f2f3; color: #0a0a0c; border-color: #f2f2f3; }
.sender { display: flex; gap: 10px; align-items: flex-end; margin-top: 12px; }

/* 工作人员布局 */
.staff-tabs :deep(.el-tabs__header) { margin-bottom: 14px; }
.tip { margin: 0 0 10px; font-size: 12px; }
.staff-panel { display: flex; gap: 16px; min-height: 440px; }
.conv-list { width: 270px; flex-shrink: 0; border: 1px solid var(--gallery-line);
  background: rgba(255, 255, 255, .02); overflow-y: auto; max-height: 470px; }
.empty.small { padding: 26px 8px; font-size: 12px; }
.conv { display: flex; align-items: center; gap: 10px; padding: 11px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, .07); cursor: pointer; }
.conv:hover { background: rgba(255, 255, 255, .05); }
.conv.active { background: rgba(255, 255, 255, .1); }
.c-avatar { width: 32px; height: 32px; flex-shrink: 0; display: grid; place-items: center;
  border: 1px solid rgba(255, 255, 255, .35); background: #141416; overflow: hidden;
  font-family: var(--gallery-mono); font-size: 12px; color: #fff; }
.c-avatar img { width: 100%; height: 100%; object-fit: cover; }
.c-main { flex: 1; min-width: 0; }
.c-top { display: flex; align-items: center; justify-content: space-between; gap: 6px; }
.c-top strong { font-size: 13px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.c-time { font-size: 10px; white-space: nowrap; }
.c-last { margin-top: 3px; font-size: 12px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.badge { min-width: 18px; height: 18px; padding: 0 5px; display: grid; place-items: center;
  background: #fff; color: #000; font-family: var(--gallery-mono); font-size: 10px; font-weight: 700; }
.chat-main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.chat-title { font-family: var(--gallery-mono); font-size: 13px; letter-spacing: .06em;
  color: #fff; margin-bottom: 10px; }
.chat-main .msg-box { flex: 1; height: auto; min-height: 320px; }

.svc-head { margin-bottom: 14px; }
.svc-sub { margin: 6px 0 0; font-size: 12px; }
.workbench-strip { display: flex; align-items: center; justify-content: space-between; gap: 14px;
  flex-wrap: wrap; padding: 12px 16px; margin-bottom: 14px; border-left: 2px solid #fff; }
.workbench-strip strong { font-size: 13px; letter-spacing: .04em; color: #fff; }
.workbench-strip p { margin: 4px 0 0; font-size: 12px; }
.wb-ops { display: flex; gap: 8px; }

.faq { padding: 18px 20px; margin-top: 4px; }
.sub-title { margin: 0 0 12px; font-size: 15px; letter-spacing: .06em; color: #f0f0f2; }

@media (max-width: 780px) {
  .staff-panel { flex-direction: column; }
  .conv-list { width: 100%; max-height: 200px; }
}
</style>