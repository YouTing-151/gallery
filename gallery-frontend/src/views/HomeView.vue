<template>
  <div class="page">
    <section class="hero card">
      <div class="hero-main">
        <h1 class="hero-title">GALLERY</h1>
        <div class="hero-ops">
          <!-- 游客显示按钮用于引导登录；已登录账号按 reward:create 权限显示，博主不能给自己打赏 -->
          <el-button v-if="canReward" type="primary" @click="onReward">打赏一杯茶</el-button>
          <!-- 直接私信博主：不用知道博主ID -->
          <el-button v-if="!user.isStaff" @click="onMessageBlogger">私信博主</el-button>
          <el-button @click="$router.push('/shop')">去小店逛逛</el-button>
        </div>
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { goodsApi, messageApi, noticeApi, rewardApi, workApi } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const user = useUserStore()
const works = ref([])
const goods = ref([])
const notices = ref([])

// 游客保留打赏入口引导登录；已登录账号必须拥有 reward:create 权限，博主本人除外
const canReward = computed(() => {
  if (!user.isLogin) return true
  if (user.roleCode === 'blogger') return false
  return (user.profile?.permissions || []).includes('reward:create')
})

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
})

// 主页直接私信博主：游客先去登录，登录后一键打开与博主的会话
async function onMessageBlogger() {
  if (!user.isLogin) {
    ElMessage.info('登录后才能私信博主哦')
    router.push('/login')
    return
  }
  try {
    const res = await messageApi.startWithBlogger()
    router.push({ path: '/messages', query: { conv: res.data } })
  } catch (e) { /* 拦截器已提示 */ }
}

async function onReward() {
  // 游客可以浏览，但打赏需要登录
  if (!user.isLogin) {
    ElMessage.info('登录后才能打赏哦')
    router.push('/login')
    return
  }
  // 博主不能给自己打赏（后端也会拦截）
  if (user.roleCode === 'blogger') {
    ElMessage.warning('博主不能给自己打赏')
    return
  }
  if (!(user.profile?.permissions || []).includes('reward:create')) {
    ElMessage.warning('当前账号没有打赏权限')
    return
  }
  try {
    const { value } = await ElMessageBox.prompt('给博主打赏一点心意（0.01 ~ 1000 元）', '打赏', {
      inputValue: '9.90',
      inputPattern: /^\d+(\.\d{1,2})?$/,
      inputErrorMessage: '最多两位小数'
    })
    await rewardApi.create(Number(value))
    ElMessage.success('打赏成功，谢谢支持')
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
  font-family: var(--font-art);
  font-size: clamp(46px, 7vw, 82px);
  font-weight: 900;
  line-height: 1;
  letter-spacing: .16em;
  color: #fff;
  /* 叠一层极淡的色差，静态时几乎看不出，移动端也能显示 */
  text-shadow: 2px 0 rgba(0, 255, 255, .16), -2px 0 rgba(255, 0, 110, .14);
}

.bio { max-width: 560px; margin: 18px 0 0; line-height: 1.95; color: #a8a8b0; font-size: 14px; }

.hero-ops { display: flex; gap: 12px; margin-top: 26px; }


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
  .hero { padding: 28px 22px; }
}
</style>