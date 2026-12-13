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
      <h2 class="section-title">评论 <span class="muted">共 {{ commentTotal }} 条</span></h2>

      <div class="editor">
        <el-input v-model="draft" type="textarea" :rows="3" maxlength="500" show-word-limit
                  placeholder="说点什么…" />
        <el-button type="primary" :loading="posting" @click="submitComment">发表评论</el-button>
      </div>

      <ul v-if="comments.length" class="list">
        <li v-for="c in comments" :key="c.id">
          <div class="head">
            <strong>{{ c.nickname || '匿名用户' }}</strong>
            <span class="muted">{{ formatTime(c.createTime) }}</span>
            <el-button v-if="canDelete(c)" link type="danger" size="small" @click="removeComment(c)">
              删除
            </el-button>
          </div>
          <p class="body">{{ c.content }}</p>
        </li>
      </ul>
      <div v-else class="empty">还没有评论，来说第一句吧</div>

      <div v-if="commentTotal > pageSize" class="pager">
        <el-pagination layout="prev, pager, next" :total="commentTotal" :page-size="pageSize"
                       :current-page="page" @current-change="onPage" background />
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { commentApi, workApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const user = useUserStore()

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
const posting = ref(false)

const workId = computed(() => route.params.id)

const typeLabel = (t) => ({ image: '图文', video: '视频', audio: '音频' }[t] || t)
const formatTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

// 作者本人可删自己的评论；管理员/博主凭 comment:delete 可删任意
const canDelete = (c) => {
  const myId = user.profile?.id
  if (myId && c.userId === myId) return true
  return (user.profile?.permissions || []).includes('comment:delete')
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
  const content = draft.value.trim()
  if (!content) {
    ElMessage.warning('评论内容不能为空')
    return
  }
  posting.value = true
  try {
    await commentApi.create(workId.value, content)
    draft.value = ''
    page.value = 1
    await loadComments()
    ElMessage.success('评论成功')
  } catch (e) { /* 拦截器已提示 */ } finally {
    posting.value = false
  }
}

async function removeComment(c) {
  try {
    await commentApi.remove(c.id)
    ElMessage.success('已删除')
    await loadComments()
  } catch (e) { /* 拦截器已提示 */ }
}

function onPage(p) {
  page.value = p
  loadComments()
}

onMounted(() => {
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
.list { list-style: none; margin: 0; padding: 0; }
.list li { padding: 16px 0; border-bottom: 1px solid rgba(255, 255, 255, .08); }
.head { display: flex; align-items: center; gap: 12px; }
.head strong { font-size: 14px; letter-spacing: .05em; }
.body { margin: 8px 0 0; line-height: 1.95; color: #a8a8b0; white-space: pre-wrap; font-size: 14px; }
.pager { display: flex; justify-content: center; margin-top: 22px; }
</style>