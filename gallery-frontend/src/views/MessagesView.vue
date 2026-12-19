<template>
  <div class="page">
    <div class="head-row">
      <h2 class="section-title" style="margin-bottom: 0">私信</h2>
      <el-button type="primary" @click="openNew">发起私信</el-button>
    </div>

    <div class="card panel">
      <!-- 左：我的会话 -->
      <aside class="conv-list">
        <div v-if="!convs.length" class="empty small">还没有会话，点右上角「发起私信」找个人聊聊吧</div>
        <div v-for="c in convs" :key="c.id" :class="['conv', { active: active?.id === c.id }]"
             @click="openConv(c)">
          <span class="c-avatar">
            <template v-if="c.type === 'service'">客</template>
            <template v-else>
              <img v-if="peer(c).avatar" :src="peer(c).avatar" alt="" />
              <span v-else>{{ peer(c).nickname.slice(0, 1).toUpperCase() }}</span>
            </template>
          </span>
          <div class="c-main">
            <div class="c-top">
              <strong>{{ peer(c).nickname }}</strong>
              <span class="muted c-time">{{ fmt(c.lastTime) }}</span>
            </div>
            <div class="c-last muted">{{ c.lastMessage || '（暂无消息）' }}</div>
          </div>
          <span v-if="c.unread > 0" class="badge">{{ c.unread }}</span>
        </div>
      </aside>

      <!-- 右：聊天窗 -->
      <section class="chat-main">
        <template v-if="active">
          <div class="chat-title">{{ peer(active).nickname }}</div>
          <div ref="msgBox" class="msg-box">
            <div v-if="!messages.length" class="empty">还没有消息，打个招呼吧</div>
            <div v-for="m in messages" :key="m.id" :class="['msg', m.mine ? 'mine' : 'other']">
              <div class="msg-who">{{ m.mine ? '我' : (m.fromNickname || peer(active).nickname) }} · {{ fmt(m.createTime) }}</div>
              <div class="msg-bubble">{{ m.content }}</div>
            </div>
          </div>
          <div class="sender">
            <el-input v-model="draft" type="textarea" :rows="2" maxlength="500" show-word-limit
                      placeholder="输入消息…" @keyup.enter.exact.prevent="send" />
            <el-button type="primary" :loading="sending" @click="send">发送</el-button>
          </div>
        </template>
        <div v-else class="empty">从左侧选择一个会话，或者发起一条新的私信</div>
      </section>
    </div>

    <!-- 发起私信：搜索用户 -->
    <el-dialog v-model="newVisible" title="发起私信" width="420px">
      <el-input v-model="keyword" placeholder="输入对方ID搜索，如 USER0000001" clearable
                @keyup.enter="search" @clear="search" />
      <div class="search-list">
        <div v-if="!results.length" class="empty small">{{ keyword.trim() ? '没有找到该ID对应的用户或博主' : '输入对方ID查找（昵称可以重名，ID唯一）' }}</div>
        <div v-for="u in results" :key="u.id" class="search-item" @click="startWith(u)">
          <span class="c-avatar">
            <img v-if="u.avatar" :src="u.avatar" alt="" />
            <span v-else>{{ (u.nickname || '用').slice(0, 1).toUpperCase() }}</span>
          </span>
          <span>{{ u.nickname }} <span class="muted uid">{{ u.userCode }}</span></span>
          <span class="muted go">发私信 →</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { messageApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const user = useUserStore()
const convs = ref([])
const active = ref(null)
const messages = ref([])
const draft = ref('')
const sending = ref(false)
const msgBox = ref(null)

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

// 会话对方是谁：service 固定是客服，private 取不是我的一方
function peer(c) {
  if (c.type === 'service') {
    return { id: 0, nickname: '客服小助手（售后咨询）', avatar: null }
  }
  const myId = user.profile?.id
  return c.userAId === myId
    ? { id: c.userBId, nickname: c.userBNickname || '用户', avatar: c.userBAvatar }
    : { id: c.userAId, nickname: c.userANickname || '用户', avatar: c.userAAvatar }
}

async function scrollBottom() {
  await nextTick()
  if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight
}

function messageChanged(list) {
  if (list.length !== messages.value.length) return true
  return list.some((m, i) => {
    const old = messages.value[i]
    return !old || old.id !== m.id || old.content !== m.content || old.createTime !== m.createTime
  })
}

async function loadConvs(silent = false) {
  try {
    const res = await messageApi.conversations()
    convs.value = res.data || []
  } catch (e) { if (!silent) convs.value = [] }
}

async function refreshActive(silent = false) {
  if (!active.value) return
  const convId = active.value.id
  try {
    const res = await messageApi.messages(convId, { page: 1, size: 200 })
    const list = res.data?.list || []
    if (messageChanged(list)) {
      messages.value = list
      await scrollBottom()
    }
  } catch (e) { if (!silent) messages.value = [] }
}

async function openConv(c) {
  active.value = c
  c.unread = 0
  // 切换会话时立即拉取；同一会话内轮询只增量刷新
  messages.value = []
  try {
    const res = await messageApi.messages(c.id, { page: 1, size: 200 })
    messages.value = res.data?.list || []
    await scrollBottom()
  } catch (e) { messages.value = [] }
}

async function send() {
  const content = draft.value.trim()
  if (!content) return ElMessage.warning('请输入要发送的内容')
  sending.value = true
  try {
    await messageApi.send(active.value.id, content)
    draft.value = ''
    await openConv(active.value)
    await loadConvs()
    const still = convs.value.find((c) => c.id === active.value.id)
    if (still) active.value = still
  } catch (e) { /* 拦截器已提示 */ } finally { sending.value = false }
}

// ---------- 发起私信 ----------
const newVisible = ref(false)
const keyword = ref('')
const results = ref([])

async function search() {
  try {
    const res = await messageApi.searchUsers(keyword.value.trim())
    results.value = res.data || []
  } catch (e) { results.value = [] }
}

function openNew() {
  keyword.value = ''
  newVisible.value = true
  search()
}

async function startWith(u) {
  try {
    const convId = await messageApi.startPrivate(u.id).then((r) => r.data)
    newVisible.value = false
    await loadConvs()
    const conv = convs.value.find((c) => c.id === convId)
    if (conv) await openConv(conv)
  } catch (e) { /* 拦截器已提示 */ }
}

let pollTimer = null
let polling = false

async function poll() {
  if (polling || sending.value || document.hidden) return
  polling = true
  try {
    await loadConvs(true)
    if (active.value) {
      const current = convs.value.find((c) => c.id === active.value.id)
      if (current) {
        current.unread = 0
        active.value = current
      }
      await refreshActive(true)
    }
    await user.loadUnread()
  } catch (e) { /* 轮询失败保持当前界面 */ } finally { polling = false }
}

onMounted(async () => {
  if (!user.profile) await user.loadProfile().catch(() => {})
  await loadConvs()
  // 从作品评论区点「私信TA」跳过来时，直接打开对应会话
  const convId = Number(route.query.conv)
  if (convId) {
    const target = convs.value.find((c) => c.id === convId)
    if (target) await openConv(target)
  }
  pollTimer = setInterval(poll, 3000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.head-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
.panel { display: flex; gap: 16px; padding: 16px; min-height: 480px; }
.conv-list { width: 260px; flex-shrink: 0; border: 1px solid var(--gallery-line);
  background: rgba(255, 255, 255, .02); overflow-y: auto; max-height: 500px; }
.empty.small { padding: 24px 10px; font-size: 12px; }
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
.msg-box { flex: 1; min-height: 320px; max-height: 420px; overflow-y: auto; padding: 12px;
  border: 1px solid var(--gallery-line); background: rgba(255, 255, 255, .02);
  display: flex; flex-direction: column; gap: 10px; }
.msg { max-width: 78%; align-self: flex-start; }
.msg.mine { align-self: flex-end; text-align: right; }
.msg-who { font-family: var(--gallery-mono); font-size: 10px; letter-spacing: .06em;
  color: var(--gallery-dim); margin-bottom: 4px; }
.msg-bubble { display: inline-block; padding: 8px 12px; font-size: 13px; line-height: 1.7;
  background: rgba(255, 255, 255, .07); border: 1px solid var(--gallery-line);
  white-space: pre-wrap; word-break: break-word; text-align: left; }
.msg.mine .msg-bubble { background: #f2f2f3; color: #0a0a0c; border-color: #f2f2f3; }
.sender { display: flex; gap: 10px; align-items: flex-end; margin-top: 12px; }

.search-list { margin-top: 12px; max-height: 280px; overflow-y: auto; }
.search-item { display: flex; align-items: center; gap: 10px; padding: 9px 6px;
  border-bottom: 1px solid rgba(255, 255, 255, .07); cursor: pointer; font-size: 13px; }
.search-item:hover { background: rgba(255, 255, 255, .05); }
.search-item .go { margin-left: auto; font-size: 11px; }
.uid { font-family: var(--gallery-mono); font-size: 11px; margin-left: 6px; }

@media (max-width: 780px) {
  .panel { flex-direction: column; }
  .conv-list { width: 100%; max-height: 200px; }
}
</style>