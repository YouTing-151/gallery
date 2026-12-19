<template>
  <div :class="embedded ? 'embedded' : 'page'">
    <div class="head">
      <h2 v-if="!embedded" class="section-title">收货地址</h2>
      <el-button type="primary" :class="{ push: embedded }" @click="openCreate">新增地址</el-button>
    </div>

    <div v-if="list.length" class="grid">
      <div v-for="a in list" :key="a.id" class="card addr">
        <div class="top">
          <strong>{{ a.receiver }}</strong>
          <span class="muted">{{ a.phone }}</span>
          <el-tag v-if="a.isDefault === 1" size="small" type="success">默认</el-tag>
        </div>
        <p>{{ a.detailAddress }}</p>
        <div class="ops">
          <el-button size="small" @click="openEdit(a)">编辑</el-button>
          <el-button v-if="a.isDefault !== 1" size="small" @click="setDefault(a)">设为默认</el-button>
          <el-button size="small" type="danger" @click="remove(a)">删除</el-button>
        </div>
      </div>
    </div>
    <div v-else class="empty card">还没有收货地址，先新增一个吧</div>

    <el-dialog v-model="visible" :title="editing ? '编辑地址' : '新增地址'" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="收货人">
          <el-input v-model="form.receiver" placeholder="2-50 字" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="11 位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="详细地址">
          <el-input v-model="form.detailAddress" type="textarea" :rows="3" placeholder="省市区 + 门牌号" />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi } from '../api'

// 嵌入小店标签页时隐藏自己的标题行
defineProps({ embedded: { type: Boolean, default: false } })
const list = ref([])
const visible = ref(false)
const editing = ref(null)
const saving = ref(false)
const form = reactive({ receiver: '', phone: '', detailAddress: '', isDefault: 0 })

async function load() {
  try {
    const res = await addressApi.list()
    list.value = res.data || []
  } catch (e) { list.value = [] }
}

function reset() {
  Object.assign(form, { receiver: '', phone: '', detailAddress: '', isDefault: 0 })
}

function openCreate() { editing.value = null; reset(); visible.value = true }
function openEdit(a) { editing.value = a; Object.assign(form, { ...a }); visible.value = true }

async function save() {
  saving.value = true
  try {
    if (editing.value) await addressApi.update(editing.value.id, { ...form })
    else await addressApi.create({ ...form })
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } catch (e) { /* 已提示 */ } finally { saving.value = false }
}

async function setDefault(a) {
  try { await addressApi.setDefault(a.id); ElMessage.success('已设为默认'); load() } catch (e) { /* 忽略 */ }
}

async function remove(a) {
  try { await ElMessageBox.confirm('确定删除该地址？', '提示', { type: 'warning' }) } catch (e) { return }
  try { await addressApi.remove(a.id); ElMessage.success('已删除'); load() } catch (e) { /* 忽略 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.embedded .head { justify-content: flex-end; margin-bottom: 14px; }
.addr p { margin: 10px 0 14px; line-height: 1.7; }
.top { display: flex; gap: 10px; align-items: center; }
.ops { display: flex; gap: 8px; }
</style>