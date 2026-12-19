<template>
  <div class="page">
    <div class="head-row">
      <h2 class="section-title">作品合集</h2>
      <el-button v-if="canCreate" type="primary" @click="openCreate">新建合集</el-button>
    </div>

    <div v-if="flatTree.length" class="card tree-card">
      <div v-for="node in flatTree" :key="node.id" class="coll"
           :style="{ paddingLeft: node.depth * 24 + 'px' }">
        <div class="node-row">
          <router-link class="node" :to="{ path: '/works', query: { collectionId: node.id } }">
            <span class="dot"></span>
            <span class="name">{{ node.name }}</span>
            <span v-if="node.children && node.children.length" class="muted">
              {{ node.children.length }} 个子合集
            </span>
            <span class="muted go">查看全部作品 →</span>
          </router-link>
          <div v-if="canUpdate || canDelete" class="coll-ops">
            <el-button v-if="canUpdate" size="small" @click="openEdit(node)">编辑</el-button>
            <el-button v-if="canDelete" size="small" type="danger" @click="remove(node)">删除</el-button>
          </div>
        </div>

        <!-- 该合集下最新几个作品 -->
        <div v-if="latest[node.id]?.length" class="latest">
          <router-link v-for="w in latest[node.id]" :key="w.id" class="mini" :to="`/works/${w.id}`">
            <span class="mini-thumb" :style="w.coverUrl ? { backgroundImage: `url(${w.coverUrl})` } : {}">
              <span v-if="!w.coverUrl" class="mini-type">{{ typeLabel(w.type) }}</span>
            </span>
            <span class="mini-title">{{ w.title }}</span>
          </router-link>
        </div>
        <p v-else class="muted no-work">该合集下还没有作品</p>
      </div>
    </div>

    <div v-else class="empty card">还没有合集</div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑合集' : '新建合集'" width="440px">
      <el-form :model="form" label-width="84px">
        <el-form-item label="合集名称" required>
          <el-input v-model="form.name" maxlength="100" placeholder="2-100 个字" />
        </el-form-item>
        <el-form-item label="上级合集">
          <el-select v-model="form.parentId" style="width: 100%">
            <el-option label="无（一级合集）" :value="0" />
            <el-option v-for="c in parentOptions" :key="c.id" :label="c.label" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序号">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
          <span class="muted sort-tip">数字越小越靠前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ editingId ? '保存修改' : '创建' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { collectionApi, workApi } from '../api'
import { useUserStore } from '../stores/user'

const user = useUserStore()
const tree = ref([])
// 每个合集 → 最新 3 个作品
const latest = reactive({})

const perms = computed(() => user.profile?.permissions || [])
const canCreate = computed(() => perms.value.includes('collection:create'))
const canUpdate = computed(() => perms.value.includes('collection:update'))
const canDelete = computed(() => perms.value.includes('collection:delete'))

// 把树压平成带层级的一维数组，方便用 paddingLeft 表现嵌套层级
const flatTree = computed(() => {
  const rows = []
  const walk = (nodes, depth) => {
    for (const node of nodes || []) {
      rows.push({ ...node, depth })
      if (node.children?.length) walk(node.children, depth + 1)
    }
  }
  walk(tree.value, 0)
  return rows
})

const typeLabel = (t) => ({ image: '图文', video: '视频', audio: '音频' }[t] || t)

// 新建/编辑合集表单
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const form = reactive({ name: '', parentId: 0, sort: 0 })

// 上级合集候选：编辑时不能把自己选成自己的上级
const parentOptions = computed(() => flatTree.value
  .filter((n) => n.id !== editingId.value)
  .map((n) => ({ id: n.id, label: `${'— '.repeat(n.depth)}${n.name}` })))

function openCreate() {
  editingId.value = null
  Object.assign(form, { name: '', parentId: 0, sort: 0 })
  dialogVisible.value = true
}

function openEdit(node) {
  editingId.value = node.id
  Object.assign(form, { name: node.name, parentId: node.parentId ?? 0, sort: node.sort ?? 0 })
  dialogVisible.value = true
}

async function save() {
  const name = (form.name || '').trim()
  if (name.length < 2 || name.length > 100) {
    ElMessage.warning('合集名称长度需在 2-100 位之间')
    return
  }
  const payload = { name, parentId: form.parentId ?? 0, sort: form.sort ?? 0 }
  saving.value = true
  try {
    if (editingId.value) {
      await collectionApi.update(editingId.value, payload)
      ElMessage.success('合集已更新')
    } else {
      await collectionApi.create(payload)
      ElMessage.success('合集已创建')
    }
    dialogVisible.value = false
    await loadAll()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

async function remove(node) {
  try {
    await ElMessageBox.confirm(`确定删除合集「${node.name}」？`, '删除确认', { type: 'warning' })
  } catch (e) { return }
  try {
    await collectionApi.remove(node.id)
    ElMessage.success('已删除')
    await loadAll()
  } catch (e) { /* 拦截器已提示 */ }
}

async function loadLatest() {
  // 先清掉旧数据，避免已删除合集的缓存残留
  Object.keys(latest).forEach((k) => delete latest[k])
  await Promise.all(flatTree.value.map(async (n) => {
    try {
      const res = await workApi.page({ page: 1, size: 3, collectionId: n.id }, { silent: true })
      latest[n.id] = res.data?.list || []
    } catch (e) {
      latest[n.id] = []
    }
  }))
}

async function loadAll() {
  try {
    const res = await collectionApi.tree()
    tree.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    tree.value = []
  }
  await loadLatest()
}

onMounted(loadAll)
</script>

<style scoped>
.head-row { display: flex; align-items: center; justify-content: space-between; }
.tree-card { padding: 8px 12px; }
.coll { padding-top: 6px; padding-bottom: 10px; border-bottom: 1px solid rgba(255, 255, 255, .07); }
.coll:last-child { border-bottom: 0; }
.node-row { display: flex; align-items: center; gap: 12px; }
.node { display: flex; align-items: center; gap: 12px; padding: 10px 6px; font-size: 15px;
  flex: 1; min-width: 0; transition: background .2s; }
.node:hover { background: rgba(255, 255, 255, .05); }
.dot { width: 6px; height: 6px; background: #fff; transform: rotate(45deg); flex-shrink: 0; }
.name { font-weight: 600; letter-spacing: .06em; }
.go { margin-left: auto; white-space: nowrap; }
.coll-ops { display: flex; gap: 6px; flex-shrink: 0; padding-right: 6px; }
.coll-ops :deep(.el-button + .el-button) { margin-left: 0; }

.latest { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; padding: 0 6px; }
.mini { display: flex; align-items: center; gap: 10px; padding: 6px 8px;
  border: 1px solid var(--gallery-line); background: rgba(255, 255, 255, .02);
  transition: border-color .2s, background .2s; min-width: 0; }
.mini:hover { border-color: rgba(255, 255, 255, .5); background: rgba(255, 255, 255, .04); }
.mini-thumb { width: 40px; height: 40px; flex-shrink: 0; background: #0d0d10 center/cover no-repeat;
  border: 1px solid var(--gallery-line); display: grid; place-items: center; }
.mini-type { font-family: var(--gallery-mono); font-size: 9px; letter-spacing: .08em; color: var(--gallery-dim); }
.mini-title { font-size: 13px; color: #e6e6e8; overflow: hidden; text-overflow: ellipsis;
  white-space: nowrap; }
.no-work { margin: 4px 6px 2px; font-size: 12px; }
.sort-tip { margin-left: 10px; font-size: 12px; }

@media (max-width: 760px) {
  .latest { grid-template-columns: 1fr; }
}
</style>