<template>
  <div class="card">
    <div class="head">
      <h2 class="section-title">举报处理</h2>
      <div class="filters">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 130px" @change="search">
          <el-option label="待处理" value="pending" />
          <el-option label="已处理" value="resolved" />
          <el-option label="已驳回" value="rejected" />
        </el-select>
        <el-select v-model="targetType" clearable placeholder="全部类型" style="width: 120px" @change="search">
          <el-option label="举报评论" value="comment" />
          <el-option label="举报用户" value="user" />
        </el-select>
      </div>
    </div>

    <el-table :data="list" style="width: 100%" empty-text="暂无举报">
      <el-table-column prop="id" label="ID" width="58" />
      <el-table-column prop="reporterNickname" label="举报人" width="96" />
      <el-table-column label="类型" width="86">
        <template #default="{ row }">
          <el-tag size="small" :type="row.targetType === 'comment' ? 'info' : 'warning'">
            {{ row.targetType === 'comment' ? '评论' : '用户' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="被举报内容" min-width="170" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.targetSummary || '（内容已删除）' }}
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" width="120" show-overflow-tooltip />
      <el-table-column prop="detail" label="补充说明" min-width="130" show-overflow-tooltip />
      <el-table-column label="状态" width="84">
        <template #default="{ row }">
          <el-tag size="small" :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="处理结果" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">
          <template v-if="row.status !== 'pending'">
            <div>{{ row.handleNote || '（无补充说明）' }}</div>
            <div class="muted result-by">{{ row.handlerNickname || '工作人员' }} · {{ row.handleTime || '' }}</div>
          </template>
          <span v-else class="muted">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="举报时间" width="155" />
      <el-table-column label="操作" width="90">
        <template #default="{ row }">
          <el-button v-if="row.status === 'pending' && canHandle" size="small" type="primary"
                     @click="openHandle(row)">处理</el-button>
          <span v-else-if="row.status !== 'pending'" class="muted handled">已处理</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-if="total > size" class="pager" background layout="prev, pager, next"
                   :total="total" :page-size="size" :current-page="page" @current-change="onPage" />

    <!-- 处理弹窗 -->
    <el-dialog v-model="visible" title="处理举报" width="500px">
      <div v-if="current" class="detail">
        <p><span class="muted">举报人：</span>{{ current.reporterNickname }}</p>
        <p><span class="muted">被举报{{ current.targetType === 'comment' ? '评论' : '用户' }}：</span>
          {{ current.targetSummary || '（内容已删除）' }}</p>
        <p><span class="muted">举报原因：</span>{{ current.reason }}<template v-if="current.detail">（{{ current.detail }}）</template></p>
      </div>
      <el-form label-width="80px">
        <el-form-item label="处理方式">
          <el-radio-group v-model="form.action">
            <el-radio v-if="current?.targetType === 'comment'" value="delete_comment">删除该评论</el-radio>
            <el-radio value="ban_user">封禁该用户</el-radio>
            <el-radio value="ignore">驳回举报</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明">
          <el-input v-model="form.note" type="textarea" :rows="3" maxlength="255" show-word-limit
                    placeholder="选填，例如：已删评并提醒；或驳回理由" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">确认处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { reportApi } from '../../api'
import { useUserStore } from '../../stores/user'

const user = useUserStore()
const canHandle = computed(() => (user.profile?.permissions || []).includes('report:handle'))

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('pending')
const targetType = ref('')

const STATUS = { pending: ['待处理', 'warning'], resolved: ['已处理', 'success'], rejected: ['已驳回', 'info'] }
const statusLabel = (s) => STATUS[s]?.[0] || s
const statusType = (s) => STATUS[s]?.[1] || 'info'

async function load() {
  try {
    const res = await reportApi.page({
      page: page.value, size: size.value,
      status: status.value || undefined, targetType: targetType.value || undefined
    })
    list.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) { list.value = [] }
}

function search() { page.value = 1; load() }
function onPage(p) { page.value = p; load() }

const visible = ref(false)
const saving = ref(false)
const current = ref(null)
const form = reactive({ action: 'delete_comment', note: '' })

function openHandle(row) {
  current.value = row
  Object.assign(form, {
    action: row.targetType === 'comment' ? 'delete_comment' : 'ban_user',
    note: ''
  })
  visible.value = true
}

async function submit() {
  saving.value = true
  try {
    await reportApi.handle(current.value.id, { ...form })
    ElMessage.success('已处理')
    visible.value = false
    load()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.filters { display: flex; gap: 10px; }
.pager { margin-top: 16px; justify-content: center; }
.detail { padding: 10px 12px; margin-bottom: 14px; background: rgba(255, 255, 255, .03);
  border: 1px solid var(--gallery-line); font-size: 13px; line-height: 1.8; }
.detail p { margin: 0; }
.handled { font-size: 12px; }
.result-by { font-size: 11px; margin-top: 2px; }
</style>