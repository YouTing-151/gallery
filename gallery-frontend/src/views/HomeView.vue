<template>
  <div class="page">
    <section class="hero card">
      <div>
        <p class="muted">单博主作品画廊</p>
        <h1>听雨 <span class="muted">BG10001</span></h1>
        <p class="bio">
          我用画笔记录城市里安静的角落。这里是我的作品陈列间，也是我的小店——
          喜欢的话可以收藏、留言，或者把它带回家。
        </p>
        <div class="stats">
          <div><strong>{{ works.length }}</strong><span>作品</span></div>
          <div><strong>{{ goods.length }}</strong><span>在售</span></div>
          <div><strong>{{ rewardTotal }}</strong><span>累计打赏(元)</span></div>
        </div>
        <el-button type="primary" @click="onReward">打赏一杯茶</el-button>
        <el-button @click="$router.push('/shop')">去小店逛逛</el-button>
      </div>
      <div class="portrait" aria-hidden="true">听雨</div>
    </section>

    <section class="block">
      <h2 class="section-title">最新作品</h2>
      <div v-if="works.length" class="grid">
        <router-link v-for="w in works" :key="w.id" :to="`/works/${w.id}`" class="card work">
          <div class="thumb" :style="w.coverUrl ? { backgroundImage: `url(${w.coverUrl})` } : {}"></div>
          <h3>{{ w.title }}</h3>
          <p class="muted">{{ w.collectionName || w.content || '查看作品详情' }}</p>
        </router-link>
      </div>
      <div v-else class="empty">还没有作品</div>
      <div class="more">
        <el-button @click="$router.push('/works')">查看全部作品</el-button>
      </div>
    </section>

    <section class="block">
      <h2 class="section-title">小店里的小东西</h2>
      <div v-if="goods.length" class="grid">
        <div v-for="g in goods" :key="g.id" class="card goods">
          <div class="thumb" :style="g.cover ? { backgroundImage: `url(${g.cover})` } : {}"></div>
          <h3>{{ g.name }}</h3>
          <p class="price">￥{{ g.price }}</p>
          <el-button size="small" @click="$router.push('/shop')">查看</el-button>
        </div>
      </div>
      <div v-else class="empty">暂无在售商品</div>
    </section>

    <section v-if="notices.length" class="block">
      <h2 class="section-title">站点公告</h2>
      <ul class="notice">
        <li v-for="n in notices" :key="n.id">
          <strong>{{ n.title }}</strong>
          <p>{{ n.content }}</p>
          <span class="muted">{{ n.createTime }}</span>
        </li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { goodsApi, noticeApi, rewardApi, workApi } from '../api'

const works = ref([])
const goods = ref([])
const notices = ref([])
const rewardTotal = ref('0.00')

onMounted(async () => {
  // 作品接口由队友实现，未就绪时静默降级，不打扰浏览体验
  try {
    const res = await workApi.page({ page: 1, size: 6 })
    works.value = res.data?.list || []
  } catch (e) { works.value = [] }

  try {
    const res = await goodsApi.page({ page: 1, size: 6, status: 1 })
    goods.value = res.data?.list || []
  } catch (e) { goods.value = [] }

  try {
    const res = await noticeApi.page({ page: 1, size: 3 })
    notices.value = res.data?.list || []
  } catch (e) { notices.value = [] }

  try {
    const res = await rewardApi.total()
    rewardTotal.value = res.data?.total ?? res.data ?? '0.00'
  } catch (e) { rewardTotal.value = '0.00' }
})

async function onReward() {
  try {
    const { value } = await ElMessageBox.prompt('给博主打赏一点心意（0.01 ~ 1000 元）', '打赏', {
      inputValue: '9.90',
      inputPattern: /^\d+(\.\d{1,2})?$/,
      inputErrorMessage: '最多两位小数'
    })
    await rewardApi.create(Number(value))
    ElMessage.success('打赏成功，谢谢支持')
    const res = await rewardApi.total()
    rewardTotal.value = res.data?.total ?? res.data
  } catch (e) { /* 取消或接口报错 */ }
}
</script>

<style scoped>
.hero { display: flex; gap: 28px; align-items: center; margin-bottom: 34px; }
.hero h1 { font-size: 32px; margin: 6px 0 14px; letter-spacing: .06em; }
.bio { max-width: 620px; line-height: 1.9; color: #5d554c; }
.stats { display: flex; gap: 34px; margin: 18px 0; }
.stats strong { font-size: 22px; display: block; }
.stats span { font-size: 12px; color: #8a8278; }
.portrait { margin-left: auto; width: 190px; height: 190px; border-radius: 50%;
  background: linear-gradient(135deg,#e9d9c6,#c79a6d); display: flex; align-items: center;
  justify-content: center; font-size: 30px; letter-spacing: .2em; color: #fff; flex-shrink: 0; }
.block { margin-bottom: 38px; }
.work h3, .goods h3 { margin: 12px 0 6px; font-size: 16px; }
.thumb { height: 150px; border-radius: 10px; background: #eee7de center/cover no-repeat; }
.price { color: var(--gallery-accent); font-weight: 700; margin: 4px 0 10px; }
.notice li { list-style: none; background: #fff; border-radius: 12px; padding: 16px 18px; margin-bottom: 12px; }
.notice p { margin: 6px 0; color: #6d655c; line-height: 1.8; }
</style>