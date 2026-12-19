<template>
  <div class="card">
    <div class="head">
      <div>
        <h2 class="section-title">用户管理</h2>
        <p class="muted scope-hint">{{ scopeHint }}</p>
      </div>
      <div class="filters">
        <el-input v-model="keyword" placeholder="账号/昵称/编号" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
        <el-select v-if="roleOptions.length > 1" v-model="role" clearable placeholder="全部角色"
                   style="width: 130px" @change="load">
          <el-option v-for="r in roleOptions" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-button type="primary" @click="openCreate">新增用户</el-button>
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无用户">
      <el-table-column prop="id" label="ID" width="55" />
      <el-table-column prop="account" label="登录账号" width="110" />
      <el-table-column prop="nickname" label="昵称" width="110" />
      <el-table-column prop="userCode" label="用户编号" width="105" />
      <el-table-column label="角色" min-width="130">
        <template #default="{ row }">
          <el-tag v-for="c in (row.roleCodes || [row.role])" :key="c" size="small" class="tag">{{ roleName(c) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" :disabled="!canManage(row)" @change="toggle(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="注册时间" width="160" />
      <el-table-column label="操作" min-width="250">
        <template #default="{ row }">
          <div class="ops">
            <template v-if="canManage(row)">
              <el-button v-if="canAssignRole" size="small" @click="openRoles(row)">分配角色</el-button>
              <el-button size="small" @click="openReset(row)">重置密码</el-button>
              <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
            </template>
            <span v-else class="muted">无权操作</span>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />

    <el-dialog v-model="roleVisible" title="分配角色" width="420px">
      <p class="muted">账号：{{ current?.account }}</p>
      <el-checkbox-group v-model="roleCodes">
        <el-checkbox v-for="r in roleOptions" :key="r.code" :value="r.code" :label="r.name" />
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
            <el-option v-for="r in roleOptions" :key="r.code" :label="r.name" :value="r.code" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="create">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置密码" width="420px">
      <p class="muted">账号：{{ current?.account }}（{{ current?.nickname }}）</p>
      <el-form label-width="90px">
        <el-form-item label="新密码">
          <el-input v-model="newPassword" type="password" show-password placeholder="6-20 位，含字母和数字" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetting" @click="saveReset">确定重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roleApi, userApi } from '../../api'
import { useUserStore } from '../../stores/user'

const user = useUserStore()

// 分权规则：博主可管理 管理员/客服/访客；管理员只能管理 访客
const BLOGGER_ROLES = ['admin', 'service', 'user']
const ADMIN_ROLES = ['user']
const allowedCodes = computed(() => (user.roleCode === 'blogger' ? BLOGGER_ROLES : ADMIN_ROLES))
// 分配角色权限只有博主有（管理员只能管理用户账号本身）
const canAssignRole = computed(() => (user.profile?.permissions || []).includes('user:assign-role'))
const scopeHint = computed(() => (user.roleCode === 'blogger'
  ? '当前身份：博主 —— 可新增、编辑、重置密码或删除 管理员 / 客服 / 访客 账号'
  : '当前身份：管理员 —— 只能管理 访客 账号'))

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const role = ref('')
const roles = ref([])
const roleVisible = ref(false)
const createVisible = ref(false)
const resetVisible = ref(false)
const resetting = ref(false)
const current = ref(null)
const roleCodes = ref([])
const newPassword = ref('')
const createForm = reactive({ account: '', nickname: '', password: '', roleCodes: [] })

const roleNameMap = computed(() => Object.fromEntries(
  (roles.value.length ? roles.value : [
    { code: 'blogger', name: '博主' }, { code: 'admin', name: '管理员' },
    { code: 'service', name: '客服' }, { code: 'user', name: '访客' }
  ]).map((r) => [r.code, r.name])
))
const roleName = (c) => roleNameMap.value[c] || c

// 可选角色只保留当前身份能管理的范围
const roleOptions = computed(() => (roles.value.length ? roles.value : [
  { code: 'admin', name: '管理员' }, { code: 'service', name: '客服' }, { code: 'user', name: '访客' }
]).filter((r) => allowedCodes.value.includes(r.code)))

// 行内能否操作：角色在管理范围内，且不是自己的账号
const canManage = (row) => allowedCodes.value.includes(row.role) && row.id !== user.profile?.id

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
  // 只保留可分配范围内的已有角色
  roleCodes.value = (row.roleCodes ? [...row.roleCodes] : [row.role])
    .filter((c) => allowedCodes.value.includes(c))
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

function openReset(row) {
  current.value = row
  newPassword.value = ''
  resetVisible.value = true
}

async function saveReset() {
  if (!newPassword.value) return ElMessage.warning('请输入新密码')
  if (!/^(?=.*[A-Za-z])(?=.*\d)[A-Za-z\d_@.$!%-]{6,20}$/.test(newPassword.value)) {
    return ElMessage.warning('密码长度 6-20 位，且必须同时包含字母和数字')
  }
  resetting.value = true
  try {
    await userApi.resetPassword(current.value.id, newPassword.value)
    ElMessage.success(`已重置 ${current.value.account} 的密码`)
    resetVisible.value = false
  } catch (e) { /* 已提示 */ } finally {
    resetting.value = false
  }
}

async function toggle(row) {
  try {
    await userApi.updateStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    load()
  } catch (e) { /* 已提示 */ }
}

function openCreate() {
  Object.assign(createForm, {
    account: '', nickname: '', password: '', roleCodes: [allowedCodes.value.includes('user') ? 'user' : allowedCodes.value[0]]
  })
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
.head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 16px; gap: 16px; }
.scope-hint { margin: 6px 0 0; font-size: 12px; }
.filters { display: flex; gap: 10px; }
.tag { margin-right: 6px; }
.ops { display: flex; align-items: center; gap: 6px; flex-wrap: nowrap; white-space: nowrap; }
.ops :deep(.el-button + .el-button) { margin-left: 0; }
.pager { margin-top: 16px; justify-content: center; }
</style>