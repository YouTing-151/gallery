<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">商品管理</h2>
      <div class="filters">
        <el-input v-model="keyword" placeholder="搜索商品名" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 130px" @change="load">
          <el-option label="在售" :value="1" />
          <el-option label="下架" :value="0" />
        </el-select>
        <el-button type="primary" @click="openCreate">新增商品</el-button>
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无商品">
      <el-table-column label="封面" width="90">
        <template #default="{ row }">
          <div class="thumb" :style="row.cover ? { backgroundImage: `url(${row.cover})` } : {}"></div>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column label="价格" width="100">
        <template #default="{ row }">￥{{ row.price }}</template>
      </el-table-column>
      <el-table-column prop="stock" label="库存" width="80" />
      <el-table-column label="上架" width="90">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="toggleStatus(row)" />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="270" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" @click="openStock(row)">调价/库存</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />

    <el-dialog v-model="formVisible" :title="editing ? '编辑商品' : '新增商品'" width="520px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" placeholder="2-100 字" /></el-form-item>
        <el-form-item label="封面">
          <el-upload :show-file-list="false" :before-upload="beforeUpload" :http-request="doUpload" accept="image/*">
            <div class="uploader" :style="form.cover ? { backgroundImage: `url(${form.cover})` } : {}">
              <span v-if="!form.cover">上传图片</span>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="不超过 2000 字" />
        </el-form-item>
        <el-form-item label="价格">
          <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="form.stock" :min="0" :step="1" />
        </el-form-item>
        <el-form-item label="上架">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="stockVisible" title="调价 / 改库存" width="380px">
      <el-form label-width="70px">
        <el-form-item label="价格"><el-input-number v-model="stockForm.price" :min="0.01" :precision="2" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="stockForm.stock" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stockVisible = false">取消</el-button>
        <el-button type="primary" @click="saveStock">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fileApi, goodsApi } from '../../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const status = ref(null)
const formVisible = ref(false)
const stockVisible = ref(false)
const editing = ref(null)
const saving = ref(false)
const current = ref(null)
const form = reactive({ name: '', cover: '', description: '', price: 1, stock: 0, status: 1 })
const stockForm = reactive({ price: 1, stock: 0 })

async function load() {
  try {
    const res = await goodsApi.page({ page: page.value, size: size.value,
      keyword: keyword.value || undefined, status: status.value ?? undefined })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function onPage(p) { page.value = p; load() }

function openCreate() {
  editing.value = null
  Object.assign(form, { name: '', cover: '', description: '', price: 1, stock: 0, status: 1 })
  formVisible.value = true
}
function openEdit(row) {
  editing.value = row
  Object.assign(form, { name: row.name, cover: row.cover, description: row.description,
    price: Number(row.price), stock: row.stock, status: row.status })
  formVisible.value = true
}

// 前端先挡一次类型与大小，后端还有白名单与 5MB 校验
function beforeUpload(file) {
  if (!file.type.startsWith('image/')) { ElMessage.error('只能上传图片'); return false }
  if (file.size > 5 * 1024 * 1024) { ElMessage.error('图片不能超过 5MB'); return false }
  return true
}

async function doUpload({ file }) {
  try {
    const res = await fileApi.upload(file)
    form.cover = res.data
    ElMessage.success('上传成功')
  } catch (e) { /* 已提示 */ }
}

async function save() {
  saving.value = true
  try {
    if (editing.value) await goodsApi.update(editing.value.id, { ...form })
    else await goodsApi.create({ ...form })
    ElMessage.success('保存成功')
    formVisible.value = false
    load()
  } catch (e) { /* 已提示 */ } finally { saving.value = false }
}

function openStock(row) {
  current.value = row
  Object.assign(stockForm, { price: Number(row.price), stock: row.stock })
  stockVisible.value = true
}

async function saveStock() {
  try {
    await goodsApi.changeStock(current.value.id, stockForm.price, stockForm.stock)
    ElMessage.success('已更新')
    stockVisible.value = false
    load()
  } catch (e) { /* 已提示 */ }
}

async function toggleStatus(row) {
  try {
    await goodsApi.changeStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('状态已更新')
    load()
  } catch (e) { /* 已提示 */ }
}

async function remove(row) {
  try { await ElMessageBox.confirm(`确定删除商品「${row.name}」？`, '危险操作', { type: 'warning' }) } catch (e) { return }
  try { await goodsApi.remove(row.id); ElMessage.success('已删除'); load() } catch (e) { /* 已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
.thumb { width: 52px; height: 52px; border: 1px solid var(--gallery-line);
  background: #0d0d10 center/cover no-repeat; filter: grayscale(1); }
.uploader { width: 120px; height: 120px; border: 1px dashed rgba(255, 255, 255, .25);
  display: flex; align-items: center; justify-content: center; color: var(--gallery-dim);
  font-size: 13px; background: rgba(255, 255, 255, .02) center/cover no-repeat; }
.pager { margin-top: 16px; justify-content: center; }
</style>