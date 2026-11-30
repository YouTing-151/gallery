<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">站点通知</h2>
      <div class="filters">
        <el-input v-model="keyword" placeholder="搜索标题/内容" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
        <el-button type="primary" @click="openCreate">发布通知</el-button>
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无通知">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="title" label="标题" width="200" />
      <el-table-column prop="content" label="内容" min-width="300" show-overflow-tooltip />
      <el-table-column prop="createTime" label="发布时间" width="175" />
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />

    <el-dialog v-model="visible" title="发布通知" width="520px">
      <el-form :model="form" label-width="70px">
        <el-form-item label="标题"><el-input v-model="form.title" placeholder="2-100 字" /></el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="2-2000 字" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { noticeApi } from '../../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const visible = ref(false)
const saving = ref(false)
const form = reactive({ title: '', content: '' })

async function load() {
  try {
    const res = await noticeApi.page({ page: page.value, size: size.value, keyword: keyword.value || undefined })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function onPage(p) { page.value = p; load() }

function openCreate() {
  Object.assign(form, { title: '', content: '' })
  visible.value = true
}

async function save() {
  saving.value = true
  try {
    await noticeApi.create({ ...form })
    ElMessage.success('已发布')
    visible.value = false
    load()
  } catch (e) { /* 已提示 */ } finally { saving.value = false }
}

async function remove(row) {
  try { await ElMessageBox.confirm(`确定删除通知「${row.title}」？`, '提示', { type: 'warning' }) } catch (e) { return }
  try { await noticeApi.remove(row.id); ElMessage.success('已删除'); load() } catch (e) { /* 已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
.pager { margin-top: 16px; justify-content: center; }
</style>