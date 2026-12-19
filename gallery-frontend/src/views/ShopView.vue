<template>
  <div class="page">
    <div class="head">
      <h2 class="section-title">小店</h2>
      <span v-if="staff" class="muted staff-tip">{{ roleLabel }}身份 · 商品只读预览，不参与下单</span>
    </div>

    <!-- 员工身份（客服 / 管理员 / 博主）：店铺换成后台操作入口 -->
    <div v-if="staff" class="card staff-banner">
      <div>
        <strong>{{ roleLabel }}工作台</strong>
        <p class="muted">商品上下架与库存调整在「商品管理」，已支付订单发货在「订单管理」。</p>
      </div>
      <div class="staff-ops">
        <el-button v-if="can('goods:update') || can('goods:create') || can('goods:stock') || can('goods:status')"
                   size="small" type="primary" @click="$router.push('/admin/goods')">商品管理</el-button>
        <el-button v-if="can('order:list')" size="small" @click="$router.push('/admin/orders')">订单管理</el-button>
      </div>
    </div>

    <el-tabs v-model="activeTab" class="shop-tabs" @tab-change="onTabChange">
      <!-- 商品 -->
      <el-tab-pane label="商品" name="goods">
        <div class="toolbar">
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
            <el-button v-if="!staff" type="primary" size="small" :disabled="g.stock <= 0" @click="openBuy(g)">
              {{ g.stock > 0 ? '立即购买' : '已售罄' }}
            </el-button>
            <el-tag v-else size="small" type="info">{{ g.stock > 0 ? '在售' : '已售罄' }}</el-tag>
          </div>
        </div>
        <div v-else class="empty card">暂无在售商品</div>
      </el-tab-pane>

      <!-- 我的订单（已并入小店，不再单独占一个导航；仅普通用户可见） -->
      <el-tab-pane v-if="user.isLogin && !user.isStaff" label="我的订单" name="orders">
        <OrdersView embedded />
      </el-tab-pane>

      <!-- 收货地址（仅普通访客/用户需要，博主/管理员/客服不显示） -->
      <el-tab-pane v-if="canUseAddress" label="收货地址" name="addresses">
        <AddressView embedded />
      </el-tab-pane>
    </el-tabs>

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
          <a class="muted add-addr" href="javascript:void(0)" style="font-size:12px"
             @click="gotoAddresses">没有地址？去新增</a>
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
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addressApi, goodsApi, orderApi } from '../api'
import { useUserStore } from '../stores/user'
import OrdersView from './OrdersView.vue'
import AddressView from './AddressView.vue'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const list = ref([])
const keyword = ref('')
const buyVisible = ref(false)
const current = ref(null)
const quantity = ref(1)
const addressId = ref(null)
const addresses = ref([])
const buying = ref(false)

// 博主/管理员/客服不需要收货地址
const canUseAddress = computed(() => user.isLogin && !user.isStaff)
// 员工身份：小店只做商品预览，下单/订单/地址都不显示
const staff = computed(() => user.isLogin && user.isStaff)
const roleLabel = computed(() => ({ blogger: '博主', admin: '管理员', service: '客服' }[user.roleCode] || '员工'))
const can = (p) => (user.profile?.permissions || []).includes(p)

const tabFromPath = (path) => {
  if (path === '/orders' && !staff.value) return 'orders'
  if (path === '/addresses' && canUseAddress.value) return 'addresses'
  return 'goods'
}
const activeTab = ref(tabFromPath(route.path))

// 地址栏/路由变化时同步标签页（例如下单成功后跳到 /orders）
watch(() => route.path, (p) => {
  if (p === '/shop' || p === '/orders' || p === '/addresses') activeTab.value = tabFromPath(p)
})

function onTabChange(name) {
  const target = name === 'orders' ? '/orders' : name === 'addresses' ? '/addresses' : '/shop'
  if (route.path !== target) router.replace(target)
}

function gotoAddresses() {
  buyVisible.value = false
  activeTab.value = 'addresses'
  router.replace('/addresses')
}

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
  // 游客可以逛小店，下单需要先登录
  if (!user.isLogin) {
    ElMessage.info('登录后才能下单哦')
    router.push('/login')
    return
  }
  current.value = g
  quantity.value = 1
  buyVisible.value = true
  loadAddresses()
}

async function submitOrder() {
  if (!addressId.value) return ElMessage.warning('请先选择收货地址')
  buying.value = true
  try {
    const res = await orderApi.create({ goodsId: current.value.id, quantity: quantity.value, addressId: addressId.value })
    const orderId = res.data
    const amount = total.value
    buyVisible.value = false
    load()
    // 下单后紧跟着问要不要支付，省得再去订单列表里找
    try {
      await ElMessageBox.confirm(`下单成功，应付 ￥${amount}，现在立即支付吗？`, '支付订单', {
        confirmButtonText: '立即支付', cancelButtonText: '稍后再付', type: 'info'
      })
      try {
        await orderApi.pay(orderId)
        ElMessage.success('支付成功')
      } catch (e) { ElMessage.warning('订单已创建，可在「我的订单」里继续支付') }
    } catch (e) { /* 选择稍后再付 */ }
    activeTab.value = 'orders'
    router.replace('/orders')
  } catch (e) { /* 拦截器已提示 */ } finally { buying.value = false }
}

onMounted(async () => {
  load()
  if (!user.profile) await user.loadProfile().catch(() => {})
  // 员工从旧链接 /orders 或 /addresses 进来时统一回到商品预览
  if (staff.value && route.path !== '/shop') router.replace('/shop')
})
</script>

<style scoped>
.head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.shop-tabs :deep(.el-tabs__header) { margin-bottom: 18px; }
.toolbar { display: flex; justify-content: flex-end; margin-bottom: 16px; }
h3 { margin: 14px 0 6px; font-size: 15px; letter-spacing: .04em; color: #f0f0f2; }
.row { display: flex; justify-content: space-between; align-items: baseline; margin: 8px 0; }
.price { font-family: var(--gallery-mono); color: #fff; font-weight: 700; letter-spacing: .06em; }
.add-addr { margin-left: 8px; }
.staff-tip { font-size: 12px; }
.staff-banner { display: flex; align-items: center; justify-content: space-between; gap: 16px;
  flex-wrap: wrap; padding: 14px 18px; margin-bottom: 16px; border-left: 2px solid #fff; }
.staff-banner strong { font-size: 14px; letter-spacing: .04em; color: #fff; }
.staff-banner p { margin: 4px 0 0; font-size: 12px; }
.staff-ops { display: flex; gap: 8px; }
</style>