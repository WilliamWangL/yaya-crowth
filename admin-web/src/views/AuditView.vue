<template>
  <div>
    <div class="page-title">
      <h2>审计日志</h2>
      <span class="sub">管理端敏感操作留痕</span>
    </div>
    <p class="page-desc">登录、内容审核、商品变更、订单归因与冲正、提现复核与打款、标准与配置变更均会写入审计日志。</p>

    <div class="filters">
      <el-select v-model="filters.action" size="small" style="width: 168px" filterable @change="search">
        <el-option label="全部动作" value="" />
        <el-option v-for="(label, code) in ACTION_LABELS" :key="code" :label="label" :value="code" />
      </el-select>
      <el-input
        v-model="filters.q"
        size="small"
        style="width: 250px"
        placeholder="搜索资源 ID 或详情"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">查询</el-button>
      <el-button size="small" @click="resetFilters">重置</el-button>
      <span class="spacer"></span>
      <span class="hint">共 {{ total }} 条记录</span>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="rows" size="small" style="width: 100%">
        <el-table-column label="时间" width="150">
          <template #default="{ row }">{{ fmtDateTime(row.createdAt, true) }}</template>
        </el-table-column>
        <el-table-column label="操作人" width="110">
          <template #default="{ row }">{{ row.userName || (row.userId ? `#${row.userId}` : '系统') }}</template>
        </el-table-column>
        <el-table-column label="动作" width="140">
          <template #default="{ row }">
            <el-tag size="small" :type="actionTag(row.action)">{{ actionLabel(row.action) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="资源" min-width="180">
          <template #default="{ row }">
            <span class="mono">{{ row.resource }}</span>
            <span class="cell-muted mono"> · {{ row.resourceId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="详情" min-width="260">
          <template #default="{ row }"><span class="small">{{ row.detail || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="IP" width="126">
          <template #default="{ row }"><span class="mono cell-muted">{{ row.ip || '—' }}</span></template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">没有符合条件的审计记录</div>
        </template>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="page"
          small
          layout="total, prev, pager, next"
          :total="total"
          :page-size="pageSize"
          @current-change="load"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { ACTION_LABELS, actionLabel, fmtDateTime } from '../utils'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 20

const filters = reactive({ action: '', q: '' })

function actionTag(action) {
  if (!action) return 'info'
  if (action.includes('REJECT') || action.includes('PAY_FAIL') || action.includes('REVERSE')) return 'danger'
  if (action.includes('APPROVE') || action.includes('CREATE') || action.includes('PAID')) return 'success'
  if (action.includes('NEEDS_INFO') || action.includes('CONFIG') || action.includes('STATUS')) return 'warning'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    const data = await api.auditLogs({
      action: filters.action,
      q: filters.q,
      page: page.value,
      pageSize
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function resetFilters() {
  filters.action = ''
  filters.q = ''
  search()
}

onMounted(load)
</script>
