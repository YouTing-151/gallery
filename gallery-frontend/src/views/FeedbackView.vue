<template>
  <div class="page">
    <div class="head-row">
      <h2 class="section-title" style="margin-bottom: 0">反馈中心</h2>
      <span class="muted">举报处理进度 · 站内通知</span>
    </div>

    <el-tabs v-model="activeTab" class="fb-tabs" @tab-change="onTabChange">
      <!-- 我的举报：管理员处理后会在这里展示完整结果 -->
      <el-tab-pane label="我的举报" name="reports">
        <div class="toolbar">
          <el-select v-model="reportStatus" clearable placeholder="全部状态" style="width: 136px"
                     @change="searchReports">
            <el-option label="待处理" value="pending" />
            <el-option label="已处理" value="resolved" />
            <el-option label="已驳回" value="rejected" />
          </el-select>
          <span class="muted">共 {{ reportTotal }} 条举报记录</span>
          <el-button size="small" class="refresh" :loading="reportLoading" @click="loadReports">刷新</el-button>
        </div>

        <div v-if="reports.length" class="report-list">
          <div v-for="r in reports" :key="r.id" class="card report-item">
            <div class="r-head">
              <div class="r-title">
                <el-tag size="small" :type="r.targetType === 'comment' ? 'info' : 'warning'">
                  {{ r.targetType === 'comment' ? '举报评论' : '举报用户' }}
                </el-tag>
                <strong>{{ r.targetSummary || '（内容已删除）' }}</strong>
              </div>
              <el-tag size="small" :type="statusType(r.status)">{{ statusLabel(r.status) }}</el-tag>
            </div>

            <div class="r-meta">
              <span>编号 #{{ r.id }}</span>
              <span>原因：{{ r.reason }}</span>
              <span v-if="r.detail">补充：{{ r.detail }}</span>
            </div>
            <div class="r-time muted">提交时间：{{ fmt(r.createTime) }}</div>

            <div v-if="r.status === 'pending'" class="pending-box">
              等待工作人员处理，处理完成后会在这里显示结果并通知你。
            </div>
            <div v-else class="result-box">
              <div class="result-title">
                <span class="mark">{{ r.status === 'resolved' ? '✓' : '×' }}</span>
                {{ r.status === 'resolved' ? '举报成立，已处理' : '举报不成立，已驳回' }}
              </div>
              <div class="result-note">{{ r.handleNote || '（无补充说明）' }}</div>
              <div class="r-time muted">
                处理人：{{ r.handlerNickname || '工作人员' }}
                <template v-if="r.handleTime"> · 处理时间：{{ fmt(r.handleTime) }}</template>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="empty card">{{ reportLoading ? '加载中…' : '还没有提交过举报' }}</div>

        <el-pagination v-if="reportTotal > reportSize" class="pager" background layout="prev, pager, next"
                       :total="reportTotal" :page-size="reportSize" :current-page="reportPage"
                       @current-change="onReportPage" />
      </el-tab-pane>

      <!-- 站内通知：消息 / 举报处理 / 订单发货等 -->
      <el-tab-pane name="notifications">
        <template #label>
          通知 <span v-if="user.unreadCount > 0" class="tab-badge">{{ user.unreadCount > 99 ? '99+' : user.unreadCount }}</span>
        </template>

        <div class="toolbar">
          <el-select v-model="notifType" clearable placeholder="全部类型" style="width: 136px"
                     @change="searchNotifs">
            <el-option label="消息" value="message" />
            <el-option label="举报" value="report" />
            <el-option label="订单" value="order" />
            <el-option label="系统" value="system" />
          </el-select>
          <el-checkbox v-model="unreadOnly" @change="searchNotifs">只看未读</el-checkbox>
          <span class="muted">共 {{ notifTotal }} 条</span>
          <el-button size="small" class="refresh" :disabled="user.unreadCount === 0" @click="markAll">全部已读</el-button>
        </div>

        <div v-if="notifs.length" class="notif-list">
          <div v-for="n in notifs" :key="n.id" :class="['card', 'notif-item', { unread: n.isRead === 0 }]"
               @click="openNotif(n)">
            <span class="dot" v-if="n.isRead === 0"></span>
            <div class="n-main">
              <div class="n-head">
                <strong>{{ n.title }}</strong>
                <span class="muted n-time">{{ fmt(n.createTime) }}</span>
              </div>
              <p class="n-content">{{ n.content || '暂无详情' }}</p>
              <div class="n-foot muted">
                <span>{{ typeLabel(n.type) }}</span>
                <span v-if="n.link" class="go">查看详情 →</span>
              </div>
            </div>
          </div>
        </div>
        <div v-else class="empty card">{{ notifLoading ? '加载中…' : (unreadOnly ? '没有未读通知' : '暂无通知') }}</div>

        <el-pagination v-if="notifTotal > notifSize" class="pager" background layout="prev, pager, next"
                       :total="notifTotal" :page-size="notifSize" :current-page="notifPage"
                       @current-change="onNotifPage" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { notificationApi, reportApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '—')

// ---------- 我的举报 ----------
const activeTab = ref(route.query.tab === 'notifications' ? 'notifications' : 'reports')
const reports = ref([])
const reportTotal = ref(0)
const reportPage = ref(1)
const reportSize = 10
const reportStatus = ref('')
const reportLoading = ref(false)

const STATUS = {
  pending: ['待处理', 'warning'],
  resolved: ['已处理', 'success'],
  rejected: ['已驳回', 'info']
}
const statusLabel = (s) => STATUS[s]?.[0] || s
const statusType = (s) => STATUS[s]?.[1] || 'info'

let lastReportSig = ''
const reportSig = (list, total) => total + '|' + list.map((r) =>
  [r.id, r.status, r.handleNote, r.handleTime, r.handlerNickname].join(':')).join('|')

async function loadReports() {
  reportLoading.value = true
  try {
    const res = await reportApi.mine({
      page: reportPage.value, size: reportSize,
      status: reportStatus.value || undefined
    })
    reports.value = res.data?.list || []
    reportTotal.value = res.data?.total || 0
    lastReportSig = reportSig(reports.value, reportTotal.value)
  } catch (e) {
    reports.value = []
    reportTotal.value = 0
  } finally {
    reportLoading.value = false
  }
}
function searchReports() { reportPage.value = 1; loadReports() }
function onReportPage(p) { reportPage.value = p; loadReports() }

// ---------- 通知 ----------
const notifs = ref([])
const notifTotal = ref(0)
const notifPage = ref(1)
const notifSize = 10
const notifType = ref('')
const unreadOnly = ref(false)
const notifLoading = ref(false)

const TYPE_LABEL = { message: '消息', report: '举报', order: '订单', system: '系统' }
const typeLabel = (t) => TYPE_LABEL[t] || '通知'

let lastNotifSig = ''
const notifSig = (list, total) => total + '|' + list.map((n) =>
  [n.id, n.isRead, n.title, n.content].join(':')).join('|')

async function loadNotifs() {
  notifLoading.value = true
  try {
    const res = await notificationApi.page({
      page: notifPage.value, size: notifSize,
      type: notifType.value || undefined,
      unreadOnly: unreadOnly.value || undefined
    })
    notifs.value = res.data?.list || []
    notifTotal.value = res.data?.total || 0
    lastNotifSig = notifSig(notifs.value, notifTotal.value)
  } catch (e) {
    notifs.value = []
    notifTotal.value = 0
  } finally {
    notifLoading.value = false
  }
}
function searchNotifs() { notifPage.value = 1; loadNotifs() }
function onNotifPage(p) { notifPage.value = p; loadNotifs() }

async function openNotif(n) {
  if (n.isRead === 0) {
    try {
      await notificationApi.read(n.id)
      n.isRead = 1
      await user.loadUnread()
    } catch (e) { /* 拦截器已提示 */ }
  }
  if (n.link) router.push(n.link)
}

async function markAll() {
  try {
    await notificationApi.readAll()
    notifs.value.forEach((n) => { n.isRead = 1 })
    await user.loadUnread()
    ElMessage.success('已全部标为已读')
  } catch (e) { /* 拦截器已提示 */ }
}

function onTabChange(name) {
  if (route.query.tab !== name) {
    router.replace({ path: '/feedback', query: { tab: name } })
  }
}

watch(() => route.query.tab, (tab) => {
  activeTab.value = tab === 'notifications' ? 'notifications' : 'reports'
})

let pollTimer = null
let polling = false

async function poll() {
  if (polling || document.hidden) return
  polling = true
  try {
    const [rRes, nRes] = await Promise.all([
      reportApi.mine({
        page: reportPage.value, size: reportSize,
        status: reportStatus.value || undefined
      }),
      notificationApi.page({
        page: notifPage.value, size: notifSize,
        type: notifType.value || undefined,
        unreadOnly: unreadOnly.value || undefined
      }),
      user.loadUnread()
    ])
    const rList = rRes.data?.list || []
    const rTotal = rRes.data?.total || 0
    const rSig = reportSig(rList, rTotal)
    if (rSig !== lastReportSig) {
      reports.value = rList
      reportTotal.value = rTotal
      lastReportSig = rSig
    }
    const nList = nRes.data?.list || []
    const nTotal = nRes.data?.total || 0
    const nSig = notifSig(nList, nTotal)
    if (nSig !== lastNotifSig) {
      notifs.value = nList
      notifTotal.value = nTotal
      lastNotifSig = nSig
    }
  } catch (e) { /* 轮询失败保持当前界面 */ } finally { polling = false }
}

onMounted(async () => {
  if (!user.profile) await user.loadProfile().catch(() => {})
  await Promise.all([loadReports(), loadNotifs(), user.loadUnread()])
  pollTimer = setInterval(poll, 5000)
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.head-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
.fb-tabs :deep(.el-tabs__header) { margin-bottom: 18px; }
.toolbar { display: flex; align-items: center; gap: 14px; margin-bottom: 16px; flex-wrap: wrap; }
.toolbar .muted { margin-right: auto; }
.refresh { border-color: var(--gallery-line-strong); }

.tab-badge {
  min-width: 16px; height: 16px; padding: 0 4px; display: inline-grid; place-items: center;
  background: #fff; color: #000; font-size: 10px; font-weight: 800; border-radius: 8px;
  margin-left: 4px; line-height: 1;
}

.report-list, .notif-list { display: flex; flex-direction: column; gap: 12px; }
.report-item { padding: 16px 18px; }
.r-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 14px; }
.r-title { display: flex; align-items: center; gap: 10px; min-width: 0; }
.r-title strong { font-size: 14px; line-height: 1.6; word-break: break-word; }
.r-meta { display: flex; flex-wrap: wrap; gap: 4px 18px; margin-top: 10px; font-size: 13px;
  color: #c9c9cf; line-height: 1.7; }
.r-time { margin-top: 6px; font-size: 12px; }

.result-box, .pending-box {
  margin-top: 12px; padding: 12px 14px; border: 1px solid var(--gallery-line);
  background: rgba(255, 255, 255, .03); font-size: 13px; line-height: 1.75;
}
.pending-box { color: var(--gallery-dim); font-family: var(--gallery-mono); font-size: 12px; }
.result-title { display: flex; align-items: center; gap: 8px; font-weight: 700; color: #fff; }
.result-title .mark {
  width: 18px; height: 18px; display: inline-grid; place-items: center; border: 1px solid #fff;
  font-family: var(--gallery-mono); font-size: 11px; line-height: 1;
}
.result-note { margin-top: 4px; color: #dedee3; word-break: break-word; }

.notif-item { display: flex; gap: 12px; padding: 15px 18px; cursor: pointer; }
.notif-item:hover { border-color: var(--gallery-line-strong); }
.notif-item.unread { background: rgba(255, 255, 255, .075); border-color: rgba(255, 255, 255, .34); }
.dot { width: 8px; height: 8px; margin-top: 6px; flex-shrink: 0; background: #fff; border-radius: 50%;
  box-shadow: 0 0 8px rgba(255, 255, 255, .8); }
.notif-item:not(.unread) .n-main { opacity: .72; }
.n-main { flex: 1; min-width: 0; }
.n-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; }
.n-head strong { font-size: 14px; line-height: 1.6; }
.n-time { font-size: 11px; white-space: nowrap; }
.n-content { margin: 6px 0 8px; font-size: 13px; line-height: 1.75; color: #cfcfd5; word-break: break-word; }
.n-foot { display: flex; justify-content: space-between; font-size: 11px; }
.n-foot .go { color: #fff; }

.pager { margin-top: 18px; justify-content: center; }
</style>