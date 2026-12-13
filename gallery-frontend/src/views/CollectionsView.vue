<template>
  <div class="page">
    <h2 class="section-title">作品合集</h2>
    <p class="muted hint">合集支持无限嵌套，点击任意一级查看该合集下的作品</p>

    <div v-if="flatTree.length" class="card tree-card">
      <ul class="tree">
        <li v-for="node in flatTree" :key="node.id" :style="{ paddingLeft: node.depth * 22 + 'px' }">
          <router-link class="node" :to="{ path: '/works', query: { collectionId: node.id } }">
            <span class="dot"></span>
            <span class="name">{{ node.name }}</span>
            <span v-if="node.children && node.children.length" class="muted">
              {{ node.children.length }} 个子合集
            </span>
            <span class="muted go">查看作品 →</span>
          </router-link>
        </li>
      </ul>
    </div>

    <div v-else class="empty card">还没有合集</div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { collectionApi } from '../api'

const tree = ref([])

// 把树压平成带层级的一维数组，方便用 paddingLeft 表现嵌套层级
const flatTree = computed(() => {
  const rows = []
  const walk = (nodes, depth) => {
    for (const node of nodes || []) {
      rows.push({ ...node, depth })
      if (node.children?.length) walk(node.children, depth + 1)
    }
  }
  walk(tree.value, 0)
  return rows
})

onMounted(async () => {
  try {
    const res = await collectionApi.tree()
    tree.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    tree.value = []
  }
})
</script>

<style scoped>
.hint { margin: -8px 0 18px; }
.tree-card { padding: 8px 12px; }
.tree { list-style: none; margin: 0; padding: 0; }
.tree li { list-style: none; }
.node { display: flex; align-items: center; gap: 12px; padding: 14px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, .07); font-size: 15px;
  transition: background .2s, padding-left .2s; }
.node:hover { background: rgba(255, 255, 255, .05); padding-left: 18px; }
.dot { width: 6px; height: 6px; background: #fff; transform: rotate(45deg); flex-shrink: 0; }
.name { font-weight: 600; letter-spacing: .06em; }
.go { margin-left: auto; }
</style>