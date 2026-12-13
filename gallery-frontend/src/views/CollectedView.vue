<template>
  <div class="page">
    <h2 class="section-title">我的收藏</h2>

    <div v-if="list.length" class="grid">
      <router-link v-for="w in list" :key="w.id" :to="`/works/${w.id}`" class="card work">
        <div class="thumb" :style="w.coverUrl ? { backgroundImage: `url(${w.coverUrl})` } : {}"></div>
        <h3>{{ w.title }}</h3>
        <p class="muted">{{ w.collectionName || '未分类' }}</p>
        <el-button size="small" link type="danger" @click.prevent="cancel(w)">取消收藏</el-button>
      </router-link>
    </div>
    <div v-else class="empty card">还没有收藏任何作品</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { workApi } from '../api'

const list = ref([])

async function load() {
  try {
    const res = await workApi.collected()
    list.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    list.value = []
  }
}

async function cancel(w) {
  try {
    await workApi.uncollect(w.id)
    list.value = list.value.filter((item) => item.id !== w.id)
    ElMessage.success('已取消收藏')
  } catch (e) { /* 拦截器已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.work h3 { margin: 12px 0 4px; font-size: 16px; }
.thumb { height: 150px; border-radius: 10px; background: #eee7de center/cover no-repeat; }
</style>