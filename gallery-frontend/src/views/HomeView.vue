<template>
  <div class="page">
    <section class="hero card">
      <div class="hero-main">
        <p class="kicker">single artist archive / bg10001</p>
        <h1 class="hero-title">GALLERY</h1>
        <p class="bio">
          一个人的作品档案。图像、声音、手作，都在这里归档——
          可以浏览、收藏、留言，也可以带走一件。
        </p>
        <div class="stats">
          <div><strong>{{ works.length }}</strong><span>WORKS</span></div>
          <div><strong>{{ goods.length }}</strong><span>ON SALE</span></div>
          <div v-if="user.isStaff"><strong>{{ rewardTotal }}</strong><span>REWARD · CNY</span></div>
        </div>
        <div class="hero-ops">
          <el-button type="primary" @click="onReward">打赏一杯茶</el-button>
          <el-button @click="$router.push('/shop')">去小店逛逛</el-button>
        </div>
      </div>

      <div class="frame" aria-hidden="true">
        <span class="frame-label">ARCHIVE / 001</span>
        <span class="frame-mark">◇</span>
        <span class="frame-code">MONO · NO COLOR</span>
      </div>
    </section>

    <section class="block">
      <h2 class="section-title">最新作品</h2>
      <div v-if="works.length" class="grid">
        <router-link v-for="w in works" :key="w.id" :to="`/works/${w.id}`" class="card work">
          <div class="thumb" :style="w.coverUrl ? { backgroundImage: `url(${w.coverUrl})` } : {}">
            <span class="idx">{{ String(w.id).padStart(3, '0') }}</span>
          </div>
          <h3>{{ w.title }}</h3>
          <p class="muted">{{ w.collectionName || w.content || '查看作品详情' }}</p>
        </router-link>
      </div>
      <div v-else class="empty">NO WORKS YET · 还没有作品</div>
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
      <div v-else class="empty">NO ITEMS · 暂无在售商品</div>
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
import { useUserStore } from '../stores/user'

const user = useUserStore()
const works = ref([])
const goods = ref([])
const notices = ref([])
const rewardTotal = ref('0.00')

onMounted(async () => {
  // 以下都是「取不到也不影响浏览」的数据，静默降级，不弹错误提示
  try {
    const res = await workApi.page({ page: 1, size: 6 }, { silent: true })
    works.value = res.data?.list || []
  } catch (e) { works.value = [] }

  try {
    const res = await goodsApi.page({ page: 1, size: 6, status: 1 }, { silent: true })
    goods.value = res.data?.list || []
  } catch (e) { goods.value = [] }

  try {
    const res = await noticeApi.page({ page: 1, size: 3 }, { silent: true })
    notices.value = res.data?.list || []
  } catch (e) { notices.value = [] }

  // 打赏总额只有博主/管理员/客服有权限，访客不必请求
  if (!user.profile) await user.loadProfile().catch(() => {})
  if (!user.isStaff) return
  try {
    const res = await rewardApi.total({ silent: true })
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
/* ---------- 首屏 ---------- */
.hero {
  display: flex;
  align-items: center;
  gap: 40px;
  padding: 40px 36px;
  margin-bottom: 44px;
  overflow: hidden;
}

.hero-main { flex: 1; min-width: 0; }

.hero-title {
  margin: 10px 0 6px;
  font-family: var(--gallery-mono);
  font-size: clamp(46px, 7vw, 82px);
  font-weight: 800;
  line-height: 1;
  letter-spacing: .16em;
  color: #fff;
  /* 叠一层极淡的色差，静态时几乎看不出，移动端也能显示 */
  text-shadow: 2px 0 rgba(0, 255, 255, .16), -2px 0 rgba(255, 0, 110, .14);
}

.bio { max-width: 560px; margin: 18px 0 0; line-height: 1.95; color: #a8a8b0; font-size: 14px; }

.stats { display: flex; gap: 1px; margin: 26px 0 24px; }
.stats > div {
  flex: 0 0 auto;
  min-width: 130px;
  padding: 12px 18px;
  border: 1px solid var(--gallery-line);
  margin-left: -1px;
  background: rgba(255, 255, 255, .02);
}
.stats strong { display: block; font-family: var(--gallery-mono); font-size: 24px;
  font-weight: 700; color: #fff; letter-spacing: .04em; }
.stats span { display: block; margin-top: 2px; font-family: var(--gallery-mono);
  font-size: 10px; letter-spacing: .22em; color: var(--gallery-dim); }

.hero-ops { display: flex; gap: 12px; }

/* 右侧装饰框：方形、细边、网格，替代原来的圆形头像 */
.frame {
  position: relative;
  width: 210px;
  height: 210px;
  flex-shrink: 0;
  border: 1px solid rgba(255, 255, 255, .3);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background:
    linear-gradient(rgba(255, 255, 255, .05) 1px, transparent 1px) 0 0 / 21px 21px,
    linear-gradient(90deg, rgba(255, 255, 255, .05) 1px, transparent 1px) 0 0 / 21px 21px,
    rgba(255, 255, 255, .015);
}
.frame::before,
.frame::after {
  content: "";
  position: absolute;
  width: 16px;
  height: 16px;
  border: 1px solid #fff;
}
.frame::before { top: -1px; left: -1px; border-right: 0; border-bottom: 0; }
.frame::after { right: -1px; bottom: -1px; border-left: 0; border-top: 0; }
.frame-label { position: absolute; top: 10px; left: 10px; font-family: var(--gallery-mono);
  font-size: 10px; letter-spacing: .2em; color: rgba(255, 255, 255, .55); }
.frame-mark { font-size: 44px; color: #fff; line-height: 1; }
.frame-code { font-family: var(--gallery-mono); font-size: 10px; letter-spacing: .22em;
  color: rgba(255, 255, 255, .4); }

/* ---------- 分区 ---------- */
.block { margin-bottom: 46px; }

.work { display: block; }
.work h3, .goods h3 { margin: 14px 0 6px; font-size: 15px; letter-spacing: .04em; color: #f0f0f2; }

.thumb { position: relative; }
.idx { position: absolute; right: 8px; bottom: 6px; font-family: var(--gallery-mono);
  font-size: 10px; letter-spacing: .18em; color: rgba(255, 255, 255, .45); }

.price { margin: 4px 0 12px; font-family: var(--gallery-mono); font-weight: 700;
  color: #fff; letter-spacing: .06em; }

.more { margin-top: 20px; }

.notice { list-style: none; margin: 0; padding: 0; }
.notice li { position: relative; background: rgba(255, 255, 255, .025);
  border: 1px solid var(--gallery-line); border-left: 2px solid rgba(255, 255, 255, .6);
  padding: 16px 18px; margin-bottom: 12px; }
.notice strong { font-size: 14px; letter-spacing: .04em; }
.notice p { margin: 8px 0; color: #a2a2aa; line-height: 1.85; font-size: 13px; }

@media (max-width: 820px) {
  .hero { flex-direction: column; align-items: flex-start; padding: 28px 22px; }
  .frame { width: 100%; height: 150px; }
  .stats { flex-wrap: wrap; }
}
</style>