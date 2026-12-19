<template>
  <div class="page">
    <div class="head-row">
      <h2 class="section-title">全部作品</h2>
      <el-button v-if="canCreate" type="primary" @click="openCreate">发布作品</el-button>
    </div>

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
      <div v-for="w in list" :key="w.id" class="card work">
        <router-link :to="`/works/${w.id}`" class="work-link">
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
        <div v-if="canUpdate || canDelete" class="work-ops">
          <el-button v-if="canUpdate" size="small" @click="openEdit(w)">编辑</el-button>
          <el-button v-if="canDelete" size="small" type="danger" @click="remove(w)">删除</el-button>
        </div>
      </div>
    </div>
    <div v-else class="empty card">没有符合条件的作品</div>

    <div v-if="total > query.size" class="pager">
      <el-pagination layout="prev, pager, next" :total="total" :page-size="query.size"
                     :current-page="query.page" @current-change="onPage" background />
    </div>

    <!-- 发布 / 编辑作品：仅拥有 work:create / work:update 权限的身份可见（博主） -->
    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑作品' : '发布作品'" width="520px">
      <el-form :model="form" label-width="84px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="100" placeholder="2-100 个字" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="图文 image" value="image" />
            <el-option label="视频 video" value="video" />
            <el-option label="音频 audio" value="audio" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属合集">
          <el-select v-model="form.collectionId" clearable placeholder="未分类" style="width: 100%">
            <el-option v-for="c in collections" :key="c.id" :label="c.label" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.content" type="textarea" :rows="3" maxlength="5000" show-word-limit
                    placeholder="作品简介（可选）" />
        </el-form-item>
        <el-form-item label="封面地址">
          <el-input v-model="form.coverUrl" maxlength="255" placeholder="图片 URL（可选）" />
        </el-form-item>
        <el-form-item label="资源地址">
          <el-input v-model="form.resourceUrl" maxlength="255" placeholder="原图 / 视频 / 音频 URL（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ editingId ? '保存修改' : '发布' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { collectionApi, workApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const user = useUserStore()
const list = ref([])
const total = ref(0)
const collections = ref([])

// 作品管理能力由权限决定：博主拥有 work:create / work:update / work:delete
const perms = computed(() => user.profile?.permissions || [])
const canCreate = computed(() => perms.value.includes('work:create'))
const canUpdate = computed(() => perms.value.includes('work:update'))
const canDelete = computed(() => perms.value.includes('work:delete'))

const query = reactive({
  page: 1,
  size: 9,
  keyword: '',
  type: null,
  collectionId: route.query.collectionId ? Number(route.query.collectionId) : null
})

const typeLabel = (t) => ({ image: '图文', video: '视频', audio: '音频' }[t] || t)

// 作品发布 / 编辑对话框
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({ title: '', type: 'image', collectionId: null, content: '', coverUrl: '', resourceUrl: '' })

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', type: 'image', collectionId: null, content: '', coverUrl: '', resourceUrl: '' })
  dialogVisible.value = true
}

function openEdit(w) {
  editingId.value = w.id
  Object.assign(form, {
    title: w.title || '',
    type: w.type || 'image',
    collectionId: w.collectionId ?? null,
    content: w.content || '',
    coverUrl: w.coverUrl || '',
    resourceUrl: w.resourceUrl || ''
  })
  dialogVisible.value = true
}

async function save() {
  const title = form.title.trim()
  if (title.length < 2 || title.length > 100) {
    ElMessage.warning('标题长度需在 2-100 位之间')
    return
  }
  const payload = {
    title,
    type: form.type,
    collectionId: form.collectionId || null,
    content: form.content || null,
    coverUrl: form.coverUrl?.trim() || null,
    resourceUrl: form.resourceUrl?.trim() || null
  }
  saving.value = true
  try {
    if (editingId.value) {
      await workApi.update(editingId.value, payload)
      ElMessage.success('作品已更新')
    } else {
      await workApi.create(payload)
      ElMessage.success('作品已发布')
    }
    dialogVisible.value = false
    reload()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

async function remove(w) {
  try {
    await ElMessageBox.confirm(`确定删除作品《${w.title}》？删除后不可恢复。`, '删除确认', { type: 'warning' })
  } catch (e) { return }
  try {
    await workApi.remove(w.id)
    ElMessage.success('已删除')
    if (list.value.length === 1 && query.page > 1) query.page -= 1
    reload()
  } catch (e) { /* 拦截器已提示 */ }
}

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
.head-row { display: flex; align-items: center; justify-content: space-between; }
.filters { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; margin-bottom: 22px; }
.work { display: flex; flex-direction: column; }
.work-link { display: block; color: inherit; text-decoration: none; }
.work h3 { margin: 14px 0 4px; font-size: 15px; letter-spacing: .04em; color: #f0f0f2; }
.thumb { position: relative; height: 160px; }
.type-tag { position: absolute; left: 0; top: 0; font-family: var(--gallery-mono);
  font-size: 10px; letter-spacing: .18em; text-transform: uppercase; color: #060607;
  background: #ececed; padding: 3px 8px; }
.meta { display: flex; gap: 16px; margin-top: 8px; }
.work-ops { display: flex; gap: 8px; margin-top: 12px; padding-top: 10px;
  border-top: 1px solid var(--gallery-line); }
.work-ops :deep(.el-button + .el-button) { margin-left: 0; }
.pager { display: flex; justify-content: center; margin-top: 28px; }
</style>