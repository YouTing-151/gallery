<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">用户管理</h2>
      <div class="filters">
        <el-input v-model="keyword" placeholder="账号/昵称/编号" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
        <el-select v-model="role" clearable placeholder="全部角色" style="width: 130px" @change="load">
          <el-option label="博主" value="blogger" />
          <el-option label="管理员" value="admin" />
          <el-option label="客服" value="service" />
          <el-option label="访客" value="user" />
        </el-select>
        <el-button type="primary" @click="openCreate">新增用户</el-button>
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无用户">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="account" label="登录账号" width="130" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="userCode" label="用户编号" width="120" />
      <el-table-column label="角色" min-width="160">
        <template #default="{ row }">
          <el-tag v-for="c in (row.roleCodes || [row.role])" :key="c" size="small" class="tag">{{ c }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="toggle(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="170" />
      <el-table-column label="操作" width="210" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openRoles(row)">分配角色</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />

    <el-dialog v-model="roleVisible" title="分配角色" width="420px">
      <p class="muted">账号：{{ current?.account }}</p>
      <el-checkbox-group v-model="roleCodes">
        <el-checkbox v-for="r in roles" :key="r.code" :value="r.code" :label="r.name" />
      </el-checkbox-group>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" @click="saveRoles">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="createVisible" title="新增用户" width="440px">
      <el-form :model="createForm" label-width="90px">
        <el-form-item label="账号"><el-input v-model="createForm.account" placeholder="4-20 位字母数字下划线" /></el-form-item>
        <el-form-item label="昵称"><el-input v-model="createForm.nickname" placeholder="2-20 字" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="createForm.password" type="password" show-password placeholder="6-20 位，含字母和数字" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="createForm.roleCodes" multiple placeholder="至少一个" style="width: 100%">
            <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="create">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roleApi, userApi } from '../../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const role = ref('')
const roles = ref([])
const roleVisible = ref(false)
const createVisible = ref(false)
const current = ref(null)
const roleCodes = ref([])
const createForm = reactive({ account: '', nickname: '', password: '', roleCodes: [] })

async function load() {
  try {
    const res = await userApi.page({ page: page.value, size: size.value,
      keyword: keyword.value || undefined, role: role.value || undefined })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function onPage(p) { page.value = p; load() }

function openRoles(row) {
  current.value = row
  roleCodes.value = row.roleCodes ? [...row.roleCodes] : [row.role]
  roleVisible.value = true
}

async function saveRoles() {
  if (!roleCodes.value.length) return ElMessage.warning('至少选择一个角色')
  try {
    await userApi.updateRoles(current.value.id, roleCodes.value)
    ElMessage.success('角色已更新')
    roleVisible.value = false
    load()
  } catch (e) { /* 已提示 */ }
}

async function toggle(row) {
  try {
    await userApi.updateStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    load()
  } catch (e) { /* 已提示 */ }
}

function openCreate() {
  Object.assign(createForm, { account: '', nickname: '', password: '', roleCodes: ['user'] })
  createVisible.value = true
}

async function create() {
  try {
    await userApi.create({ ...createForm })
    ElMessage.success('创建成功')
    createVisible.value = false
    load()
  } catch (e) { /* 已提示 */ }
}

async function remove(row) {
  try { await ElMessageBox.confirm(`确定删除用户 ${row.account}？`, '危险操作', { type: 'warning' }) } catch (e) { return }
  try { await userApi.remove(row.id); ElMessage.success('已删除'); load() } catch (e) { /* 已提示 */ }
}

onMounted(async () => {
  try {
    const res = await roleApi.list()
    roles.value = res.data || []
  } catch (e) { roles.value = [] }
  load()
})
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
.tag { margin-right: 6px; }
.pager { margin-top: 16px; justify-content: center; }
</style>