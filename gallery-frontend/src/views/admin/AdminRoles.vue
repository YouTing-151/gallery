<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">角色与权限</h2>
      <span class="muted">共 {{ allPermissions.length }} 项权限，勾选后立即生效</span>
    </div>

    <div class="grid">
      <div v-for="r in roles" :key="r.id" class="role-card">
        <div class="top">
          <strong>{{ r.name }}</strong>
          <el-tag size="small">{{ r.code }}</el-tag>
        </div>
        <p class="muted">{{ r.description }}</p>
        <p class="muted">{{ r.permissionCodes?.length || 0 }} 项权限 · {{ r.userCount || 0 }} 人</p>
        <el-button size="small" type="primary" plain @click="open(r)">编辑权限</el-button>
      </div>
    </div>

    <el-dialog v-model="visible" :title="`编辑「${current?.name}」的权限`" width="720px" top="6vh">
      <div v-for="group in groups" :key="group.module" class="group">
        <div class="group-head">
          <strong>{{ group.module }}</strong>
          <el-checkbox :model-value="isAllChecked(group)"
                       @change="(v) => toggleGroup(group, v)">全选</el-checkbox>
        </div>
        <el-checkbox-group v-model="checked">
          <el-checkbox v-for="p in group.items" :key="p.code" :value="p.code">{{ p.name }}（{{ p.code }}）</el-checkbox>
        </el-checkbox-group>
      </div>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { roleApi } from '../../api'

const roles = ref([])
const allPermissions = ref([])
const visible = ref(false)
const current = ref(null)
const checked = ref([])

// 按 module 分组展示，便于按功能域勾选
const groups = computed(() => {
  const map = new Map()
  for (const p of allPermissions.value) {
    const m = p.module || '其他'
    if (!map.has(m)) map.set(m, [])
    map.get(m).push(p)
  }
  return [...map.entries()].map(([module, items]) => ({ module, items }))
})

async function load() {
  const res = await roleApi.list()
  roles.value = res.data || []
}

function open(r) {
  current.value = r
  checked.value = [...(r.permissionCodes || [])]
  visible.value = true
}

const isAllChecked = (g) => g.items.every((p) => checked.value.includes(p.code))
function toggleGroup(g, v) {
  const codes = g.items.map((p) => p.code)
  if (v) checked.value = [...new Set([...checked.value, ...codes])]
  else checked.value = checked.value.filter((c) => !codes.includes(c))
}

async function save() {
  try {
    await roleApi.updatePermissions(current.value.id, checked.value)
    ElMessage.success('权限已保存')
    visible.value = false
    load()
  } catch (e) { /* 已提示 */ }
}

onMounted(async () => {
  try {
    const res = await roleApi.permissionsAll()
    allPermissions.value = res.data || []
  } catch (e) { allPermissions.value = [] }
  load()
})
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 16px; }
.role-card { border: 1px solid var(--gallery-line); padding: 16px; background: rgba(255, 255, 255, .03); }
.top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.group { margin-bottom: 18px; }
.group-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;
  border-bottom: 1px dashed rgba(255, 255, 255, .16); padding-bottom: 6px; }
</style>