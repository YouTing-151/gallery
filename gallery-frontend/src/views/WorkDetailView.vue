<template>
  <div class="page">
    <div v-if="work" class="card">
      <h1>{{ work.title }}</h1>
      <p class="muted">{{ work.createTime }} · 合集：{{ work.collectionName || '未分类' }}</p>
      <div class="cover" :style="work.cover ? { backgroundImage: `url(${work.cover})` } : {}"></div>
      <p class="content">{{ work.content }}</p>
      <div class="ops">
        <el-button :type="liked ? 'primary' : 'default'" @click="onLike">
          {{ liked ? '已点赞' : '点赞' }} {{ work.likeCount ?? 0 }}
        </el-button>
        <el-button :type="collected ? 'primary' : 'default'" @click="onCollect">
          {{ collected ? '已收藏' : '收藏' }} {{ work.collectCount ?? 0 }}
        </el-button>
      </div>
    </div>
    <div v-else class="empty card">作品接口尚未就绪（由队友开发），这里暂时没有内容</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { workApi } from '../api'

const route = useRoute()
const work = ref(null)
const liked = ref(false)
const collected = ref(false)

onMounted(async () => {
  try {
    const res = await workApi.detail(route.params.id)
    work.value = res.data
  } catch (e) { work.value = null }
})

async function onLike() {
  try {
    await workApi.like(route.params.id)
    liked.value = true
    ElMessage.success('已点赞')
  } catch (e) { /* 未登录或接口未就绪 */ }
}

async function onCollect() {
  try {
    await workApi.collect(route.params.id)
    collected.value = true
    ElMessage.success('已收藏')
  } catch (e) { /* 同上 */ }
}
</script>

<style scoped>
h1 { font-size: 26px; margin: 0 0 8px; }
.cover { height: 380px; border-radius: 12px; background: #eee7de center/cover no-repeat; margin: 18px 0; }
.content { line-height: 2; color: #4f4840; white-space: pre-wrap; }
.ops { display: flex; gap: 12px; margin-top: 20px; }
</style>