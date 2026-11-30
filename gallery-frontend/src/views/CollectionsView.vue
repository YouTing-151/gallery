<template>
  <div class="page">
    <h2 class="section-title">作品合集</h2>
    <div v-if="list.length" class="grid">
      <div v-for="c in list" :key="c.id" class="card">
        <div class="thumb" :style="c.cover ? { backgroundImage: `url(${c.cover})` } : {}"></div>
        <h3>{{ c.name }}</h3>
        <p class="muted">{{ c.description || '暂无简介' }}</p>
        <span class="muted">{{ c.workCount ?? 0 }} 件作品</span>
      </div>
    </div>
    <div v-else class="empty card">合集模块由队友开发中，接口就绪后自动显示</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { collectionApi } from '../api'

const list = ref([])
onMounted(async () => {
  try {
    const res = await collectionApi.page({ page: 1, size: 20 })
    list.value = res.data?.list || []
  } catch (e) { list.value = [] }
})
</script>

<style scoped>
h3 { margin: 12px 0 6px; font-size: 16px; }
.thumb { height: 140px; border-radius: 10px; background: #eee7de center/cover no-repeat; }
</style>