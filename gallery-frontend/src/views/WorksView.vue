<template>
  <div class="page">
    <h2 class="section-title">全部作品</h2>

    <div class="card filters">
      <el-input v-model="query.keyword" placeholder="搜索作品标题" clearable style="width: 240px"
                @keyup.enter="reload" />
      <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 140px">
        <el-option label="图文" value="image" />
        <el-option label="视频" value="video" />
        <el-option label="音频" value="audio" />
      </el-select>
      <el-select v-model="query.collectionId" placeholder="全部合集" clearable style="width: 180px">
        <el-option v-for="c in collections" :key="c.id" :label="c.label" :value="c.id" />
      </el-select>
      <el-button type="primary" @click="reload">筛选</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div v-if="list.length" class="grid">
      <router-link v-for="w in list" :key="w.id" :to="`/works/${w.id}`" class="card work">
        <div class="thumb" :style="w.coverUrl ? { backgroundImage: `url(${w.coverUrl})` } : {}">
          <span class="type-tag">{{ typeLabel(w.type) }}</span>
        </div>
        <h3>{{ w.title }}</h3>
        <p class="muted">{{ w.collectionName || '未分类' }}</p>
        <div class="meta">
          <span class="muted">赞 {{ w.likeCount ?? 0 }}</span>
          <span class="muted">藏 {{ w.collectCount ?? 0 }}</span>
        </div>
      </router-link>
    </div>
    <div v-else class="empty card">没有符合条件的作品</div>

    <div v-if="total > query.size" class="pager">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="query.size"
                     :current-page="query.page" @current-change="onPage" background />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { collectionApi, workApi } from '../api'

const route = useRoute()
const list = ref([])
const total = ref(0)
const collections = ref([])

const query = reactive({
  page: 1,
  size: 9,
  keyword: '',
  type: null,
  collectionId: route.query.collectionId ? Number(route.query.collectionId) : null
})

const typeLabel = (t) => ({ image: '图文', video: '视频', audio: '音频' }[t] || t)

async function reload() {
  const params = { page: query.page, size: query.size }
  if (query.keyword) params.keyword = query.keyword
  if (query.type) params.type = query.type
  if (query.collectionId) params.collectionId = query.collectionId
  try {
    const res = await workApi.page(params)
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  }
}

function onPage(p) {
  query.page = p
  reload()
}

function reset() {
  query.keyword = ''
  query.type = null
  query.collectionId = null
  query.page = 1
  reload()
}

onMounted(async () => {
  reload()
  try {
    const res = await collectionApi.list()
    const rows = Array.isArray(res.data) ? res.data : []
    // 下拉里用父合集名拼出路径，嵌套层级一眼能看懂
    const nameById = new Map(rows.map((c) => [c.id, c.name]))
    collections.value = rows.map((c) => ({
      id: c.id,
      label: c.parentId && nameById.get(c.parentId)
        ? `${nameById.get(c.parentId)} / ${c.name}`
        : c.name
    }))
  } catch (e) {
    collections.value = []
  }
})
</script>

<style scoped>
.filters { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 22px; }
.work { display: block; }
.work h3 { margin: 14px 0 4px; font-size: 15px; letter-spacing: .04em; color: #f0f0f2; }
.thumb { position: relative; height: 160px; }
.type-tag { position: absolute; left: 0; top: 0; font-family: var(--gallery-mono);
  font-size: 10px; letter-spacing: .18em; text-transform: uppercase; color: #060607;
  background: #ececed; padding: 3px 8px; }
.meta { display: flex; gap: 16px; margin-top: 8px; }
.pager { display: flex; justify-content: center; margin-top: 28px; }
</style>