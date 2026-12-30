<template>
  <div>
    <div class="page-title">
      <h2>食谱审核</h2>
      <span class="sub">审核通过后立即在小程序食谱库上线</span>
    </div>
    <p class="page-desc">检查月龄、过敏原标注与制作步骤，支持批量通过待审食谱；驳回与需补充会记录审核轨迹。</p>

    <div class="filters">
      <el-select v-model="filters.status" size="small" style="width: 132px" @change="search">
        <el-option label="全部状态" value="ALL" />
        <el-option label="待审核" value="PENDING_REVIEW" />
        <el-option label="需补充" value="NEEDS_INFO" />
        <el-option label="已发布" value="PUBLISHED" />
        <el-option label="已驳回" value="REJECTED" />
      </el-select>
      <el-input
        v-model="filters.q"
        size="small"
        style="width: 210px"
        placeholder="搜索食谱标题"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">查询</el-button>
      <el-button size="small" @click="resetFilters">重置</el-button>
      <span class="spacer"></span>
      <span class="hint">已选 {{ selection.length }} 条待审食谱</span>
      <el-button size="small" type="primary" :disabled="!selection.length" @click="batchApprove">
        批量通过
      </el-button>
    </div>

    <div class="split-2">
      <div class="table-panel">
        <el-table
          ref="tableRef"
          v-loading="loading"
          :data="rows"
          size="small"
          row-key="id"
          style="width: 100%"
          @selection-change="onSelectionChange"
          @row-click="openDetail"
        >
          <el-table-column type="selection" width="38" :selectable="selectable" />
          <el-table-column label="食谱" min-width="190">
            <template #default="{ row }">
              <div class="cell-title">{{ row.title }}</div>
              <div class="cell-sub">{{ row.subtitle || '—' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="月龄" width="72">
            <template #default="{ row }">{{ row.monthsMin }} 月+</template>
          </el-table-column>
          <el-table-column label="时长" width="68">
            <template #default="{ row }">{{ row.minutes }} 分钟</template>
          </el-table-column>
          <el-table-column label="难度" width="70">
            <template #default="{ row }">{{ DIFFICULTY_LABELS[row.difficulty] || row.difficulty }}</template>
          </el-table-column>
          <el-table-column label="标签" min-width="130">
            <template #default="{ row }">
              <div class="tag-gap">
                <el-tag v-for="tag in row.tags" :key="tag" size="small" type="info">{{ tag }}</el-tag>
                <span v-if="!row.tags?.length" class="cell-muted">—</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="过敏原" min-width="120">
            <template #default="{ row }">
              <div class="tag-gap">
                <el-tag v-for="item in row.allergens" :key="item" size="small" type="danger">{{ item }}</el-tag>
                <span v-if="!row.allergens?.length" class="cell-muted">无</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="94">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(RECIPE_STATUS, row.status).type">
                {{ statusMeta(RECIPE_STATUS, row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="126">
            <template #default="{ row }">{{ fmtShort(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="122" class-name="col-actions">
            <template #default="{ row }">
              <el-button size="small" text type="primary" @click.stop="openDetail(row)">查看</el-button>
              <el-button
                size="small"
                text
                type="primary"
                :disabled="!isReviewable(row.status)"
                @click.stop="openReview(row)"
              >
                审核
              </el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-hint">没有符合条件的食谱</div>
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

      <div class="detail-panel">
        <template v-if="detail">
          <div class="flex-between">
            <h4 style="margin: 0">{{ detail.title }}</h4>
            <el-tag size="small" :type="statusMeta(RECIPE_STATUS, detail.status).type">
              {{ statusMeta(RECIPE_STATUS, detail.status).label }}
            </el-tag>
          </div>
          <div class="detail-scroll mt-12">
            <p class="small muted" style="line-height: 1.7; margin: 0 0 4px">{{ detail.summary || '暂无简介' }}</p>

            <div class="sec">基础信息</div>
            <div class="detail-line"><span class="k">月龄</span><span class="v">{{ detail.monthsMin }} 月+</span></div>
            <div class="detail-line"><span class="k">制作时长</span><span class="v">{{ detail.minutes }} 分钟</span></div>
            <div class="detail-line">
              <span class="k">难度</span>
              <span class="v">{{ DIFFICULTY_LABELS[detail.difficulty] || detail.difficulty }}</span>
            </div>
            <div class="detail-line">
              <span class="k">提交时间</span>
              <span class="v">{{ fmtDateTime(detail.createdAt) }}</span>
            </div>

            <div class="sec">过敏原</div>
            <div class="chip-row">
              <el-tag v-for="item in detail.allergens" :key="item" size="small" type="danger">{{ item }}</el-tag>
              <span v-if="!detail.allergens?.length" class="small muted">未标注过敏原</span>
            </div>

            <div class="sec">食材用量</div>
            <div v-for="item in detail.ingredients" :key="item.name" class="ingredient-row">
              <span>{{ item.name }}</span>
              <span class="muted">{{ item.amount }}</span>
            </div>
            <div v-if="!detail.ingredients?.length" class="small muted">暂无食材</div>

            <div class="sec">制作步骤</div>
            <div v-for="step in detail.steps" :key="step.stepNo" class="step-row">
              <span class="no">{{ step.stepNo }}</span>
              <span>{{ step.content }}</span>
            </div>
            <div v-if="!detail.steps?.length" class="small muted">暂无步骤</div>

            <template v-if="detail.tip">
              <div class="sec">喂养提示</div>
              <div class="small" style="line-height: 1.7">{{ detail.tip }}</div>
            </template>

            <div class="sec">审核轨迹</div>
            <div v-for="(item, index) in detail.timeline" :key="index" class="timeline-item">
              <span class="tm">{{ fmtShort(item.createdAt) }}</span>
              <span>{{ actionLabel(item.action) }}<span v-if="item.detail" class="muted"> · {{ item.detail }}</span></span>
            </div>
            <div v-if="!detail.timeline?.length" class="small muted">暂无审核记录</div>
          </div>

          <div class="detail-actions">
            <el-button
              size="small"
              type="primary"
              :disabled="!isReviewable(detail.status)"
              @click="openReview(detail)"
            >
              进入审核
            </el-button>
            <el-button size="small" @click="refresh">刷新详情</el-button>
          </div>
        </template>
        <div v-else class="empty-hint">
          <el-icon style="font-size: 22px; color: var(--ink-4)"><Dish /></el-icon>
          <div style="margin-top: 8px">从左侧选择一条食谱查看详情与审核轨迹</div>
        </div>
      </div>
    </div>

    <el-dialog v-model="reviewVisible" title="食谱审核" width="480px" destroy-on-close>
      <div v-if="reviewTarget">
        <div class="flex-between mb-12">
          <div>
            <div class="cell-title">{{ reviewTarget.title }}</div>
            <div class="cell-sub">
              {{ reviewTarget.monthsMin }} 月+ · {{ reviewTarget.minutes }} 分钟 ·
              {{ DIFFICULTY_LABELS[reviewTarget.difficulty] || reviewTarget.difficulty }}
            </div>
          </div>
          <el-tag size="small" :type="statusMeta(RECIPE_STATUS, reviewTarget.status).type">
            {{ statusMeta(RECIPE_STATUS, reviewTarget.status).label }}
          </el-tag>
        </div>
        <div class="review-hint">
          通过后食谱立即发布；需补充会退回内容运营修改后重新提交；驳回会终止本次审核。
        </div>
        <el-form label-position="top">
          <el-form-item label="审核动作">
            <el-radio-group v-model="reviewForm.action">
              <el-radio-button value="APPROVE">通过</el-radio-button>
              <el-radio-button value="NEEDS_INFO" :disabled="reviewTarget.status !== 'PENDING_REVIEW'">
                需补充
              </el-radio-button>
              <el-radio-button value="REJECT">驳回</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="审核意见（可选）">
            <el-input
              v-model="reviewForm.comment"
              type="textarea"
              :rows="3"
              maxlength="160"
              show-word-limit
              placeholder="例如：过敏原需补充“鱼类”，步骤 2 建议细化火候"
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReview">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import {
  actionLabel,
  DIFFICULTY_LABELS,
  fmtDateTime,
  fmtShort,
  RECIPE_STATUS,
  statusMeta
} from '../utils'

const route = useRoute()
const tableRef = ref()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const selection = ref([])
const detail = ref(null)
const currentId = ref(null)

const filters = reactive({
  status: route.query.status || 'ALL',
  q: ''
})

const reviewVisible = ref(false)
const reviewTarget = ref(null)
const submitting = ref(false)
const reviewForm = reactive({ action: 'APPROVE', comment: '' })

function isReviewable(status) {
  return status === 'PENDING_REVIEW' || status === 'NEEDS_INFO'
}

function selectable(row) {
  return row.status === 'PENDING_REVIEW'
}

async function load() {
  loading.value = true
  try {
    const data = await api.recipes({
      status: filters.status,
      q: filters.q,
      page: page.value,
      pageSize
    })
    rows.value = data.records || []
    total.value = data.total || 0
    if (currentId.value && !rows.value.some((row) => row.id === currentId.value)) {
      detail.value = null
      currentId.value = null
    }
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function refresh() {
  await load()
  if (currentId.value) {
    await loadDetail(currentId.value)
  }
}

async function loadDetail(id) {
  try {
    detail.value = await api.recipe(id)
  } catch (e) {
    ElMessage.error(e.message)
  }
}

function openDetail(row) {
  currentId.value = row.id
  loadDetail(row.id)
}

function onSelectionChange(selected) {
  selection.value = selected
}

function search() {
  page.value = 1
  load()
}

function resetFilters() {
  filters.status = 'ALL'
  filters.q = ''
  search()
}

function openReview(row) {
  reviewTarget.value = row
  reviewForm.action = 'APPROVE'
  reviewForm.comment = ''
  reviewVisible.value = true
}

async function submitReview() {
  if (!reviewTarget.value) return
  submitting.value = true
  try {
    await api.reviewRecipe(reviewTarget.value.id, reviewForm.action, reviewForm.comment)
    const label = reviewForm.action === 'APPROVE' ? '已通过并发布' : reviewForm.action === 'NEEDS_INFO' ? '已标记需补充' : '已驳回'
    ElMessage.success(`${reviewTarget.value.title} ${label}`)
    reviewVisible.value = false
    currentId.value = reviewTarget.value.id
    await refresh()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

async function batchApprove() {
  const ids = selection.value.map((row) => row.id)
  if (!ids.length) return
  try {
    await ElMessageBox.confirm(`确认批量通过 ${ids.length} 条待审核食谱？通过后将立即在小程序上线。`, '批量通过', {
      type: 'warning',
      confirmButtonText: '确认通过',
      cancelButtonText: '取消'
    })
    const approved = await api.batchApprove(ids)
    ElMessage.success(`已通过 ${approved} 条食谱`)
    tableRef.value?.clearSelection()
    refresh()
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '批量审核失败')
    }
  }
}

onMounted(load)
</script>
