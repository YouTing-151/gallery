<template>
  <div class="page">
    <div class="head">
      <h2 class="section-title">小店</h2>
      <el-input v-model="keyword" placeholder="搜索商品" clearable style="width: 220px"
                @keyup.enter="load" @clear="load" />
    </div>

    <div v-if="list.length" class="grid">
      <div v-for="g in list" :key="g.id" class="card">
        <div class="thumb" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : {}"></div>
        <h3>{{ g.name }}</h3>
        <p class="muted">{{ g.description }}</p>
        <div class="row">
          <span class="price">￥{{ g.price }}</span>
          <span class="muted">库存 {{ g.stock }}</span>
        </div>
        <el-button type="primary" size="small" :disabled="g.stock <= 0" @click="openBuy(g)">
          {{ g.stock > 0 ? '立即购买' : '已售罄' }}
        </el-button>
      </div>
    </div>
    <div v-else class="empty card">暂无在售商品</div>

    <el-dialog v-model="buyVisible" title="确认下单" width="440px">
      <el-form label-width="80px">
        <el-form-item label="商品">{{ current?.name }}</el-form-item>
        <el-form-item label="单价">￥{{ current?.price }}</el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="quantity" :min="1" :max="Math.min(99, current?.stock || 1)" />
        </el-form-item>
        <el-form-item label="收货地址">
          <el-select v-model="addressId" placeholder="请选择收货地址" style="width: 100%">
            <el-option v-for="a in addresses" :key="a.id" :label="`${a.receiver} ${a.phone} ${a.detailAddress}`" :value="a.id" />
          </el-select>
          <router-link to="/addresses" class="muted" style="font-size:12px">没有地址？去新增</router-link>
        </el-form-item>
        <el-form-item label="合计">
          <strong class="price">￥{{ total }}</strong>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="buyVisible = false">取消</el-button>
        <el-button type="primary" :loading="buying" @click="submitOrder">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { addressApi, goodsApi, orderApi } from '../api'

const router = useRouter()
const list = ref([])
const keyword = ref('')
const buyVisible = ref(false)
const current = ref(null)
const quantity = ref(1)
const addressId = ref(null)
const addresses = ref([])
const buying = ref(false)

const total = computed(() => {
  if (!current.value) return '0.00'
  return (Number(current.value.price) * quantity.value).toFixed(2)
})

async function load() {
  try {
    const res = await goodsApi.page({ page: 1, size: 20, status: 1, keyword: keyword.value || undefined })
    list.value = res.data?.list || []
  } catch (e) { list.value = [] }
}

async function loadAddresses() {
  try {
    const res = await addressApi.list()
    addresses.value = res.data || []
    const def = addresses.value.find((a) => a.isDefault === 1)
    addressId.value = def?.id || addresses.value[0]?.id || null
  } catch (e) { addresses.value = [] }
}

function openBuy(g) {
  current.value = g
  quantity.value = 1
  buyVisible.value = true
  loadAddresses()
}

async function submitOrder() {
  if (!addressId.value) return ElMessage.warning('请先选择收货地址')
  buying.value = true
  try {
    await orderApi.create({ goodsId: current.value.id, quantity: quantity.value, addressId: addressId.value })
    ElMessage.success('下单成功，去订单页支付')
    buyVisible.value = false
    load()
    router.push('/orders')
  } catch (e) { /* 拦截器已提示 */ } finally { buying.value = false }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px; }
h3 { margin: 12px 0 6px; font-size: 16px; }
.thumb { height: 150px; border-radius: 10px; background: #eee7de center/cover no-repeat; }
.row { display: flex; justify-content: space-between; align-items: baseline; margin: 8px 0; }
.price { color: var(--gallery-accent); font-weight: 700; }
</style>