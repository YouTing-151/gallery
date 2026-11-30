<template>
  <div class="page">
    <div class="head">
      <h2 class="section-title">订单中心</h2>
      <div class="filters">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 150px" @change="load">
          <el-option label="待支付" value="pending" />
          <el-option label="已支付" value="paid" />
          <el-option label="已发货" value="shipped" />
          <el-option label="已完成" value="done" />
          <el-option label="已取消" value="cancelled" />
        </el-select>
        <el-input v-model="keyword" placeholder="订单号/商品名" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
      </div>
    </div>

    <el-table :data="list" class="card" style="width: 100%" empty-text="暂无订单">
      <el-table-column prop="orderNo" label="订单号" width="190" />
      <el-table-column prop="goodsName" label="商品" min-width="140" />
      <el-table-column prop="quantity" label="数量" width="70" />
      <el-table-column label="金额" width="100">
        <template #default="{ row }">￥{{ row.totalAmount }}</template>
      </el-table-column>
      <el-table-column prop="receiver" label="收货人" width="100" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="tagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="170" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'pending'" size="small" type="primary" @click="act('pay', row)">支付</el-button>
          <el-button v-if="row.status === 'pending'" size="small" @click="act('cancel', row)">取消</el-button>
          <el-button v-if="row.status === 'paid' && user.isStaff" size="small" type="primary" @click="act('ship', row)">发货</el-button>
          <el-button v-if="row.status === 'shipped'" size="small" @click="act('complete', row)">确认收货</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../api'
import { useUserStore } from '../stores/user'

const user = useUserStore()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const keyword = ref('')

const STATUS = { pending: ['待支付', 'warning'], paid: ['已支付', 'success'],
  shipped: ['已发货', 'info'], done: ['已完成', 'success'], cancelled: ['已取消', 'info'] }
const statusLabel = (s) => STATUS[s]?.[0] || s
const tagType = (s) => STATUS[s]?.[1] || 'info'

async function load() {
  try {
    const res = await orderApi.page({ page: page.value, size: size.value,
      status: status.value || undefined, keyword: keyword.value || undefined })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function onPage(p) { page.value = p; load() }

async function act(type, row) {
  const text = { pay: '确认支付该订单？', ship: '确认已发货？', complete: '确认收到货？', cancel: '取消该订单会回补库存，确定？' }[type]
  try { await ElMessageBox.confirm(text, '操作确认', { type: 'warning' }) } catch (e) { return }
  try {
    await orderApi[type](row.id)
    ElMessage.success('操作成功')
    load()
  } catch (e) { /* 已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 12px; }
.pager { margin-top: 18px; justify-content: center; }
</style>