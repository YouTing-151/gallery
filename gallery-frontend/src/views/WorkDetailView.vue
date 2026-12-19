<template>
  <div class="page">
    <div v-if="work" class="card">
      <h1>{{ work.title }}</h1>
      <p class="muted">
        {{ formatTime(work.createTime) }} · 合集：{{ work.collectionName || '未分类' }}
      </p>

      <div class="cover" :style="work.coverUrl ? { backgroundImage: `url(${work.coverUrl})` } : {}">
        <span v-if="!work.coverUrl" class="muted">{{ typeLabel(work.type) }}</span>
      </div>

      <p class="content">{{ work.content || '暂无简介' }}</p>

      <a v-if="work.resourceUrl" class="resource" :href="work.resourceUrl" target="_blank" rel="noreferrer">
        查看原始素材 ↗
      </a>

      <div class="ops">
        <el-button :type="liked ? 'primary' : 'default'" :loading="busyLike" @click="toggleLike">
          {{ liked ? '已点赞' : '点赞' }} {{ likeCount }}
        </el-button>
        <el-button :type="collected ? 'primary' : 'default'" :loading="busyCollect" @click="toggleCollect">
          {{ collected ? '已收藏' : '收藏' }} {{ collectCount }}
        </el-button>
      </div>
    </div>

    <div v-else class="empty card">作品不存在或已被删除</div>

    <section v-if="work" class="card comments">
      <h2 class="section-title">
        评论与评价 <span class="muted">共 {{ commentTotal }} 条</span>
        <span v-if="avgRating" class="muted">· 本页平均 {{ avgRating }} 分</span>
      </h2>

      <!-- 发表评价：星级 + 文字 -->
      <div class="editor">
        <div class="rating-row">
          <span class="muted">给这个作品打几分：</span>
          <el-rate v-model="rating" />
          <span class="rating-text">{{ rating }} 星</span>
        </div>
        <el-input v-model="draft" type="textarea" :rows="3" maxlength="500" show-word-limit
                  placeholder="说点什么…（你的评价会带上上面的星级）" />
        <el-button type="primary" :loading="posting" @click="submitComment">发表评价</el-button>
      </div>

      <ul v-if="comments.length" class="list">
        <li v-for="c in comments" :key="c.id">
          <div class="head">
            <span class="c-avatar">
              <img v-if="c.avatar" :src="c.avatar" alt="" />
              <span v-else>{{ (c.nickname || '匿').slice(0, 1).toUpperCase() }}</span>
            </span>
            <div class="who-line">
              <strong>{{ c.nickname || '匿名用户' }}</strong>
              <span v-if="c.userCode" class="muted uid">{{ c.userCode }}</span>
              <el-rate :model-value="c.rating ?? 5" disabled size="small" class="c-rate" />
            </div>
            <span class="muted time">{{ formatTime(c.createTime) }}</span>
          </div>
          <p class="body">{{ c.content }}</p>
          <div class="c-ops">
            <el-button link size="small" :type="c.liked ? 'primary' : 'default'" @click="toggleCommentLike(c)">
              {{ c.liked ? '已赞' : '点赞' }} {{ c.likeCount ?? 0 }}
            </el-button>
            <el-button v-if="canMessage(c)" link type="primary" size="small" @click="openMessage(c)">
              私信TA
            </el-button>
            <el-button v-if="canReport(c)" link type="warning" size="small" @click="openReport('comment', c.id, '这条评论')">
              举报评论
            </el-button>
            <el-button v-if="canReport(c)" link type="warning" size="small" @click="openReport('user', c.userId, c.nickname || '该用户')">
              举报该用户
            </el-button>
            <el-button v-if="canDelete(c)" link type="danger" size="small" @click="removeComment(c)">
              删除
            </el-button>
          </div>
        </li>
      </ul>
      <div v-else class="empty">还没有评论，来说第一句吧</div>

      <div v-if="commentTotal > pageSize" class="pager">
        <el-pagination layout="prev, pager, next" :total="commentTotal" :page-size="pageSize"
                       :current-page="page" @current-change="onPage" background />
      </div>
    </section>

    <!-- 举报弹窗：可举报评论或用户 -->
    <el-dialog v-model="reportVisible" title="提交举报" width="440px">
      <p class="muted" style="margin-top: 0">举报对象：{{ reportTargetName }}</p>
      <el-form label-width="80px">
        <el-form-item label="举报原因">
          <el-select v-model="reportForm.reason" placeholder="请选择举报原因" style="width: 100%">
            <el-option v-for="r in REPORT_REASONS" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input v-model="reportForm.detail" type="textarea" :rows="3" maxlength="500" show-word-limit
                    placeholder="选填，简单说明一下情况" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reportVisible = false">取消</el-button>
        <el-button type="primary" :loading="reportSubmitting" @click="submitReport">提交举报</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { commentApi, messageApi, reportApi, workApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const user = useUserStore()

// 游客可以看作品和评论，但点赞/收藏/评论/举报需要登录
function requireLogin() {
  if (user.isLogin) return true
  ElMessage.info('登录后才能进行这个操作哦')
  router.push('/login')
  return false
}

const work = ref(null)
const liked = ref(false)
const collected = ref(false)
const likeCount = ref(0)
const collectCount = ref(0)
const busyLike = ref(false)
const busyCollect = ref(false)

const comments = ref([])
const commentTotal = ref(0)
const page = ref(1)
const pageSize = 10
const draft = ref('')
const rating = ref(5)
const posting = ref(false)

const workId = computed(() => route.params.id)

const typeLabel = (t) => ({ image: '图文', video: '视频', audio: '音频' }[t] || t)
const formatTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

// 当前页评论的平均分（一位小数）
const avgRating = computed(() => {
  if (!comments.value.length) return ''
  const sum = comments.value.reduce((acc, c) => acc + (c.rating ?? 5), 0)
  return (sum / comments.value.length).toFixed(1)
})

// 作者本人可删自己的评论；拥有 comment:delete 权限的博主/管理员可删任意评论
const canDelete = (c) => {
  const myId = user.profile?.id
  if (user.isLogin && myId != null && c.userId != null && Number(c.userId) === Number(myId)) return true
  return (user.profile?.permissions || []).includes('comment:delete')
}

// 不能举报自己的评论 / 自己；博主和管理员有处理权限，直接使用删除/后台处理，不再显示举报入口
const canReport = (c) => {
  const myId = user.profile?.id
  if (!user.isLogin || !myId || c.userId === myId) return false
  const perms = user.profile?.permissions || []
  if (perms.includes('report:handle') || perms.includes('comment:delete')) return false
  return true
}

// 评论区可直接私信：登录后、不是自己、对方是普通用户或博主
const canMessage = (c) => {
  const myId = user.profile?.id
  return user.isLogin && myId && c.userId !== myId && ['user', 'blogger'].includes(c.role)
}

async function openMessage(c) {
  try {
    const res = await messageApi.startPrivate(c.userId)
    router.push({ path: '/messages', query: { conv: res.data } })
  } catch (e) { /* 拦截器已提示 */ }
}

async function loadWork() {
  try {
    const res = await workApi.detail(workId.value)
    work.value = res.data
    liked.value = Boolean(res.data?.liked)
    collected.value = Boolean(res.data?.collected)
    likeCount.value = res.data?.likeCount ?? 0
    collectCount.value = res.data?.collectCount ?? 0
  } catch (e) {
    work.value = null
  }
}

async function loadComments() {
  try {
    const res = await commentApi.page(workId.value, { page: page.value, size: pageSize })
    comments.value = res.data?.list || []
    commentTotal.value = res.data?.total || 0
  } catch (e) {
    comments.value = []
    commentTotal.value = 0
  }
}

async function toggleLike() {
  if (!requireLogin()) return
  busyLike.value = true
  try {
    if (liked.value) {
      await workApi.unlike(workId.value)
      liked.value = false
      likeCount.value = Math.max(likeCount.value - 1, 0)
      ElMessage.success('已取消点赞')
    } else {
      await workApi.like(workId.value)
      liked.value = true
      likeCount.value += 1
      ElMessage.success('已点赞')
    }
  } catch (e) { /* 拦截器已提示 */ } finally {
    busyLike.value = false
  }
}

async function toggleCollect() {
  if (!requireLogin()) return
  busyCollect.value = true
  try {
    if (collected.value) {
      await workApi.uncollect(workId.value)
      collected.value = false
      collectCount.value = Math.max(collectCount.value - 1, 0)
      ElMessage.success('已取消收藏')
    } else {
      await workApi.collect(workId.value)
      collected.value = true
      collectCount.value += 1
      ElMessage.success('已收藏')
    }
  } catch (e) { /* 拦截器已提示 */ } finally {
    busyCollect.value = false
  }
}

async function submitComment() {
  if (!requireLogin()) return
  const content = draft.value.trim()
  if (!content) {
    ElMessage.warning('评论内容不能为空')
    return
  }
  posting.value = true
  try {
    await commentApi.create(workId.value, content, rating.value)
    draft.value = ''
    rating.value = 5
    page.value = 1
    await loadComments()
    ElMessage.success('评价成功')
  } catch (e) { /* 拦截器已提示 */ } finally {
    posting.value = false
  }
}

// 给某条评论点赞 / 取消点赞
async function toggleCommentLike(c) {
  if (!requireLogin()) return
  try {
    if (c.liked) {
      await commentApi.unlike(c.id)
      c.liked = false
      c.likeCount = Math.max((c.likeCount ?? 0) - 1, 0)
    } else {
      await commentApi.like(c.id)
      c.liked = true
      c.likeCount = (c.likeCount ?? 0) + 1
    }
  } catch (e) { /* 拦截器已提示 */ }
}

async function removeComment(c) {
  try {
    await commentApi.remove(c.id)
    ElMessage.success('已删除')
    await loadComments()
  } catch (e) { /* 拦截器已提示 */ }
}

// ---------- 举报 ----------
const REPORT_REASONS = ['垃圾广告', '人身攻击 / 辱骂', '虚假信息', '侵权 / 盗用', '其他']
const reportVisible = ref(false)
const reportSubmitting = ref(false)
const reportTargetName = ref('')
const reportForm = reactive({ targetType: '', targetId: null, reason: '', detail: '' })

function openReport(type, id, name) {
  if (!requireLogin()) return
  Object.assign(reportForm, { targetType: type, targetId: id, reason: '', detail: '' })
  reportTargetName.value = name
  reportVisible.value = true
}

async function submitReport() {
  if (!reportForm.reason) {
    ElMessage.warning('请选择举报原因')
    return
  }
  reportSubmitting.value = true
  try {
    await reportApi.create({ ...reportForm })
    ElMessage.success('举报已提交，博主或管理员会尽快处理')
    reportVisible.value = false
  } catch (e) { /* 拦截器已提示 */ } finally {
    reportSubmitting.value = false
  }
}

function onPage(p) {
  page.value = p
  loadComments()
}

onMounted(async () => {
  // 先确保登录资料就绪，避免直接打开作品页时自己的评论短暂不显示删除按钮
  if (user.isLogin && !user.profile) await user.loadProfile().catch(() => {})
  loadWork()
  loadComments()
})
</script>

<style scoped>
h1 { margin: 0 0 10px; font-family: var(--gallery-mono); font-size: 26px;
  letter-spacing: .1em; color: #fff; }
.cover { height: 400px; margin: 20px 0; border: 1px solid var(--gallery-line);
  background: #0d0d10 center/cover no-repeat;
  filter: grayscale(1) contrast(1.06); display: flex; align-items: center; justify-content: center;
  transition: filter .4s; }
.cover:hover { filter: grayscale(0) contrast(1); }
.content { line-height: 2; color: #a8a8b0; white-space: pre-wrap; font-size: 14px; }
.resource { display: inline-block; margin-top: 14px; font-family: var(--gallery-mono);
  font-size: 12px; letter-spacing: .1em; color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, .5); padding-bottom: 2px; }
.ops { display: flex; gap: 12px; margin-top: 24px; padding-top: 20px;
  border-top: 1px solid var(--gallery-line); }
.comments { margin-top: 24px; }
.editor { display: flex; flex-direction: column; align-items: flex-end; gap: 12px; margin-bottom: 22px; }
.rating-row { align-self: flex-start; display: flex; align-items: center; gap: 10px; }
.rating-text { font-family: var(--gallery-mono); font-size: 12px; color: var(--gallery-dim); }
.list { list-style: none; margin: 0; padding: 0; }
.list li { padding: 16px 0; border-bottom: 1px solid rgba(255, 255, 255, .08); }
.head { display: flex; align-items: center; gap: 10px; }
.c-avatar { width: 30px; height: 30px; flex-shrink: 0; display: grid; place-items: center;
  border: 1px solid rgba(255, 255, 255, .35); background: #141416; overflow: hidden;
  font-family: var(--gallery-mono); font-size: 12px; color: #fff; }
.c-avatar img { width: 100%; height: 100%; object-fit: cover; }
.who-line { display: flex; align-items: center; gap: 8px; min-width: 0; flex-wrap: wrap; }
.head strong { font-size: 14px; letter-spacing: .05em; }
.c-rate { --el-rate-icon-size: 13px; height: 18px; }
.uid { font-family: var(--gallery-mono); font-size: 10px; letter-spacing: .06em; }
.time { margin-left: auto; white-space: nowrap; }
.body { margin: 8px 0 4px; line-height: 1.95; color: #a8a8b0; white-space: pre-wrap; font-size: 14px; }
.c-ops { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.c-ops :deep(.el-button + .el-button) { margin-left: 0; }
.pager { display: flex; justify-content: center; margin-top: 22px; }
</style>