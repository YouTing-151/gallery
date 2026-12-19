<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">订单管理</h2>
      <div class="filters">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 140px" @change="load">
          <el-option label="待支付" value="pending" />
          <el-option label="已支付" value="paid" />
          <el-option label="已发货" value="shipped" />
          <el-option label="已完成" value="done" />
          <el-option label="已取消" value="cancelled" />
          <el-option label="已退款" value="refunded" />
        </el-select>
        <el-input v-model="keyword" placeholder="订单号/商品/收货人" clearable style="width: 200px"
                  @keyup.enter="load" @clear="load" />
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无订单">
      <el-table-column prop="orderNo" label="订单号" width="205" />
      <el-table-column prop="goodsName" label="商品" min-width="120" />
      <el-table-column prop="quantity" label="数量" width="60" />
      <el-table-column label="金额" width="90">
        <template #default="{ row }">￥{{ row.totalAmount }}</template>
      </el-table-column>
      <el-table-column label="收货信息" min-width="170">
        <template #default="{ row }">
          <div>{{ row.receiver }} {{ row.phone }}</div>
          <div class="muted">{{ row.address }}</div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="85">
        <template #default="{ row }">
          <el-tag size="small" :type="STATUS[row.status]?.[1] || 'info'">{{ STATUS[row.status]?.[0] || row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="155" />
      <el-table-column label="操作" width="230">
        <template #default="{ row }">
          <div class="ops">
            <el-button v-if="row.status === 'pending'" size="small" @click="act('cancel', row)">关闭订单</el-button>
            <el-button v-if="row.status === 'paid'" size="small" type="primary" @click="act('ship', row)">发货</el-button>
            <el-button v-if="row.status === 'paid'" size="small" type="danger" plain @click="act('refund', row)">退款</el-button>
            <el-button v-if="row.status === 'shipped'" size="small" type="danger" plain @click="act('refund', row)">退货退款</el-button>
            <span v-if="!['pending', 'paid', 'shipped'].includes(row.status)" class="muted">-</span>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../../api'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const keyword = ref('')

const STATUS = { pending: ['待支付', 'warning'], paid: ['已支付', 'success'],
  shipped: ['已发货', 'info'], done: ['已完成', 'success'], cancelled: ['已取消', 'info'],
  refunded: ['已退款', 'danger'] }

async function load() {
  try {
    const res = await orderApi.page({ page: page.value, size: size.value,
      status: status.value || undefined, keyword: keyword.value || undefined })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function onPage(p) { page.value = p; load() }

const ACT_TEXT = {
  ship: ['确认该订单已发货？', '发货确认'],
  refund: ['确认给该订单退货退款？退款后库存会回补，状态变为「已退款」。', '退款确认'],
  cancel: ['确认关闭这笔待付款订单？关闭后库存会回补。', '关闭订单']
}
const ACT_OK = { ship: '已发货', refund: '已退款，库存已回补', cancel: '订单已关闭' }

async function act(type, row) {
  const [text, title] = ACT_TEXT[type]
  try { await ElMessageBox.confirm(text, title, { type: 'warning' }) } catch (e) { return }
  try { await orderApi[type](row.id); ElMessage.success(ACT_OK[type]); load() } catch (e) { /* 已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
.pager { margin-top: 16px; justify-content: center; }
.ops { display: flex; align-items: center; gap: 6px; white-space: nowrap; }
.ops :deep(.el-button + .el-button) { margin-left: 0; }
</style>