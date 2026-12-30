<template>
  <div>
    <div class="page-title">
      <h2>提现审核</h2>
      <span class="sub">初审 → 复核 → 打款，双人复核</span>
    </div>
    <p class="page-desc">提现申请先冻结用户余额；初审与复核需由不同审核员完成，任一环节驳回或打款失败都会解冻余额。</p>

    <div class="alert-line">
      <el-icon><WarningFilled /></el-icon>
      <span>
        双人复核：初审人与复核人必须不同；单笔金额 ≥ ¥100 标记为「关注」，复核前请核对用户返利台账与提现历史。
      </span>
    </div>

    <div class="mini-stats">
      <div class="mini-stat clickable" @click="quickFilter('REVIEWING')">
        <div class="k">待初审</div>
        <div class="v">{{ counts.REVIEWING }}</div>
        <div class="s">余额已冻结，等待第一人审核</div>
      </div>
      <div class="mini-stat clickable" @click="quickFilter('REVIEWED')">
        <div class="k">待复核</div>
        <div class="v">{{ counts.REVIEWED }}</div>
        <div class="s">初审通过，等待第二人复核</div>
      </div>
      <div class="mini-stat clickable" @click="quickFilter('APPROVED')">
        <div class="k">待打款</div>
        <div class="v">{{ counts.APPROVED }}</div>
        <div class="s">复核通过，等待财务打款</div>
      </div>
      <div class="mini-stat clickable" @click="quickFilter('PAID')">
        <div class="k">已完成</div>
        <div class="v">{{ counts.PAID }}</div>
        <div class="s">累计已完成提现单</div>
      </div>
    </div>

    <div class="filters">
      <el-select v-model="filters.status" size="small" style="width: 132px" @change="search">
        <el-option label="全部状态" value="ALL" />
        <el-option v-for="(meta, code) in WITHDRAW_STATUS" :key="code" :label="meta.label" :value="code" />
      </el-select>
      <el-input
        v-model="filters.q"
        size="small"
        style="width: 220px"
        placeholder="搜索提现单号"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">查询</el-button>
      <el-button size="small" @click="resetFilters">重置</el-button>
      <span class="spacer"></span>
      <el-button size="small" @click="exportCsv">
        <el-icon><Download /></el-icon>&nbsp;导出当前页
      </el-button>
    </div>

    <div class="table-panel">
      <el-table v-loading="loading" :data="rows" size="small" style="width: 100%">
        <el-table-column label="提现单" min-width="160">
          <template #default="{ row }">
            <div class="cell-title mono">{{ row.withdrawNo }}</div>
            <div class="cell-sub">
              <span v-if="row.risk === 'ATTENTION'" class="tag-soft orange">关注 · 大额</span>
              <span v-else class="cell-muted">风控通过</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户" width="110">
          <template #default="{ row }">{{ row.userNickname || `#${row.userId}` }}</template>
        </el-table-column>
        <el-table-column label="金额" width="96" align="right">
          <template #default="{ row }">
            <span :class="row.risk === 'ATTENTION' ? 'money-orange' : 'money-strong'">{{ money(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="方式" width="94">
          <template #default="{ row }">{{ WITHDRAW_METHOD[row.method] || row.method }}</template>
        </el-table-column>
        <el-table-column label="收款账户" width="110">
          <template #default="{ row }"><span class="mono">{{ row.accountToken || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="初审" min-width="128">
          <template #default="{ row }">
            <template v-if="row.firstReviewName">
              <div>{{ row.firstReviewName }}</div>
              <div class="cell-sub">{{ fmtShort(row.firstReviewAt) }}</div>
            </template>
            <span v-else class="cell-muted">待初审</span>
          </template>
        </el-table-column>
        <el-table-column label="复核" min-width="128">
          <template #default="{ row }">
            <template v-if="row.secondReviewName">
              <div>{{ row.secondReviewName }}</div>
              <div class="cell-sub">{{ fmtShort(row.secondReviewAt) }}</div>
            </template>
            <span v-else class="cell-muted">待复核</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="94">
          <template #default="{ row }">
            <el-tag size="small" :type="statusMeta(WITHDRAW_STATUS, row.status).type">
              {{ statusMeta(WITHDRAW_STATUS, row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="申请时间" width="126">
          <template #default="{ row }">{{ fmtShort(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="152" class-name="col-actions">
          <template #default="{ row }">
            <template v-if="row.status === 'REVIEWING'">
              <el-button size="small" text type="primary" @click="openAction(row, 'FIRST_APPROVE')">初审通过</el-button>
              <el-button size="small" text type="danger" @click="openAction(row, 'FIRST_REJECT')">驳回</el-button>
            </template>
            <template v-else-if="row.status === 'REVIEWED'">
              <el-button size="small" text type="primary" @click="openAction(row, 'SECOND_APPROVE')">复核通过</el-button>
              <el-button size="small" text type="danger" @click="openAction(row, 'SECOND_REJECT')">驳回</el-button>
            </template>
            <template v-else-if="row.status === 'APPROVED'">
              <el-button size="small" text type="primary" @click="openAction(row, 'PAY_SUCCESS')">打款成功</el-button>
              <el-button size="small" text type="danger" @click="openAction(row, 'PAY_FAIL')">打款失败</el-button>
            </template>
            <el-button v-else size="small" text @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-hint">没有符合条件的提现单</div>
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

    <el-dialog v-model="actionVisible" :title="actionMeta.title" width="480px" destroy-on-close>
      <div v-if="actionTarget">
        <div class="flex-between mb-12">
          <div>
            <div class="cell-title mono">{{ actionTarget.withdrawNo }}</div>
            <div class="cell-sub">{{ actionTarget.userNickname || `#${actionTarget.userId}` }} · {{ WITHDRAW_METHOD[actionTarget.method] || actionTarget.method }}</div>
          </div>
          <span class="money-strong">{{ money(actionTarget.amount) }}</span>
        </div>

        <div v-if="actionMeta.danger" class="alert-line">
          <el-icon><WarningFilled /></el-icon>
          <span>{{ actionMeta.hint }}</span>
        </div>
        <div v-else class="alert-line blue">
          <el-icon><InfoFilled /></el-icon>
          <span>{{ actionMeta.hint }}</span>
        </div>

        <el-form label-position="top">
          <el-form-item :label="actionMeta.commentLabel">
            <el-input
              v-model="actionForm.comment"
              type="textarea"
              :rows="3"
              maxlength="160"
              show-word-limit
              :placeholder="actionMeta.placeholder"
            />
          </el-form-item>
        </el-form>

        <div v-if="sameReviewer" class="tag-soft red" style="height: auto; padding: 6px 9px; line-height: 1.6">
          你已完成该单初审，复核需由另一位审核员完成。
        </div>
      </div>
      <template #footer>
        <el-button @click="actionVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="submitting"
          :disabled="sameReviewer"
          @click="submitAction"
        >
          {{ actionMeta.confirmText }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="提现单详情" width="520px">
      <template v-if="detailRow">
        <div class="detail-line"><span class="k">提现单号</span><span class="v mono">{{ detailRow.withdrawNo }}</span></div>
        <div class="detail-line"><span class="k">用户</span><span class="v">{{ detailRow.userNickname || `#${detailRow.userId}` }}</span></div>
        <div class="detail-line"><span class="k">金额</span><span class="v money-strong">{{ money(detailRow.amount) }}</span></div>
        <div class="detail-line"><span class="k">收款方式</span><span class="v">{{ WITHDRAW_METHOD[detailRow.method] || detailRow.method }} · {{ detailRow.accountToken || '—' }}</span></div>
        <div class="detail-line"><span class="k">状态</span><span class="v">{{ statusMeta(WITHDRAW_STATUS, detailRow.status).label }}</span></div>
        <div class="detail-line"><span class="k">初审</span><span class="v">{{ detailRow.firstReviewName || '—' }} {{ detailRow.firstReviewAt ? fmtDateTime(detailRow.firstReviewAt) : '' }}</span></div>
        <div class="detail-line"><span class="k">复核</span><span class="v">{{ detailRow.secondReviewName || '—' }} {{ detailRow.secondReviewAt ? fmtDateTime(detailRow.secondReviewAt) : '' }}</span></div>
        <div class="detail-line"><span class="k">打款时间</span><span class="v">{{ fmtDateTime(detailRow.paidAt) }}</span></div>
        <div class="detail-line"><span class="k">申请时间</span><span class="v">{{ fmtDateTime(detailRow.createdAt) }}</span></div>
        <div class="sec" style="margin-top: 14px">处理备注</div>
        <div class="small" style="line-height: 1.75">{{ detailRow.remark || '暂无备注' }}</div>
      </template>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { session } from '../store'
import {
  downloadCsv,
  fmtDateTime,
  fmtShort,
  money,
  statusMeta,
  WITHDRAW_METHOD,
  WITHDRAW_STATUS
} from '../utils'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = 10
const counts = reactive({ REVIEWING: 0, REVIEWED: 0, APPROVED: 0, PAID: 0 })

const filters = reactive({ status: 'ALL', q: '' })

const actionVisible = ref(false)
const actionTarget = ref(null)
const actionType = ref('FIRST_APPROVE')
const actionForm = reactive({ comment: '' })
const submitting = ref(false)

const detailVisible = ref(false)
const detailRow = ref(null)

const ACTION_META = {
  FIRST_APPROVE: {
    title: '提现初审通过',
    hint: '初审通过后将进入待复核，必须由另一位审核员完成复核。',
    commentLabel: '初审意见（可选）',
    placeholder: '例如：已核对返利台账与提现历史',
    confirmText: '初审通过'
  },
  FIRST_REJECT: {
    title: '提现初审驳回',
    hint: '驳回后立即解冻用户余额，本次提现流程终止。',
    commentLabel: '驳回原因',
    placeholder: '请填写驳回原因，将展示在提现单备注中',
    confirmText: '确认驳回',
    danger: true
  },
  SECOND_APPROVE: {
    title: '提现复核通过',
    hint: '复核通过后进入待打款，请确认收款账户信息无误。',
    commentLabel: '复核意见（可选）',
    placeholder: '例如：账户校验通过，同意打款',
    confirmText: '复核通过'
  },
  SECOND_REJECT: {
    title: '提现复核驳回',
    hint: '驳回后解冻用户余额，提现单标记为已驳回。',
    commentLabel: '驳回原因',
    placeholder: '请填写驳回原因',
    confirmText: '确认驳回',
    danger: true
  },
  PAY_SUCCESS: {
    title: '确认打款成功',
    hint: '打款成功后将扣减用户已结算余额与冻结金额，并写入钱包流水。',
    commentLabel: '打款备注（可选）',
    placeholder: '例如：微信零钱转账成功，单号 xxx',
    confirmText: '确认已打款'
  },
  PAY_FAIL: {
    title: '标记打款失败',
    hint: '打款失败会解冻用户余额并退回可提现余额，请与用户说明后重新发起。',
    commentLabel: '失败原因',
    placeholder: '例如：支付渠道返回账户异常',
    confirmText: '确认失败并解冻',
    danger: true
  }
}

const actionMeta = computed(() => ACTION_META[actionType.value] || ACTION_META.FIRST_APPROVE)

const sameReviewer = computed(() => {
  if (!actionTarget.value || !actionType.value.startsWith('SECOND')) return false
  return actionTarget.value.firstReviewBy != null && actionTarget.value.firstReviewBy === session.admin?.id
})

async function load() {
  loading.value = true
  try {
    const data = await api.withdrawals({
      status: filters.status,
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

async function loadCounts() {
  const statuses = ['REVIEWING', 'REVIEWED', 'APPROVED', 'PAID']
  try {
    const results = await Promise.all(
      statuses.map((status) => api.withdrawals({ status, page: 1, pageSize: 1 }))
    )
    statuses.forEach((status, index) => {
      counts[status] = results[index].total || 0
    })
  } catch (e) {
    // 统计失败不阻塞列表
  }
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

function quickFilter(status) {
  filters.status = status
  page.value = 1
  load()
}

function openAction(row, type) {
  actionTarget.value = row
  actionType.value = type
  actionForm.comment = ''
  actionVisible.value = true
}

async function submitAction() {
  if (!actionTarget.value) return
  submitting.value = true
  try {
    const id = actionTarget.value.id
    if (actionType.value === 'FIRST_APPROVE' || actionType.value === 'FIRST_REJECT') {
      await api.firstReview(id, actionType.value === 'FIRST_APPROVE', actionForm.comment)
    } else if (actionType.value === 'SECOND_APPROVE' || actionType.value === 'SECOND_REJECT') {
      await api.secondReview(id, actionType.value === 'SECOND_APPROVE', actionForm.comment)
    } else {
      await api.payout(id, actionType.value === 'PAY_SUCCESS', actionForm.comment)
    }
    ElMessage.success(`${actionMeta.value.title}已完成`)
    actionVisible.value = false
    await Promise.all([load(), loadCounts()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}

function openDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

function exportCsv() {
  if (!rows.value.length) {
    ElMessage.warning('当前页没有可导出的数据')
    return
  }
  downloadCsv(
    `提现单-${new Date().toISOString().slice(0, 10)}.csv`,
    ['提现单号', '用户', '金额', '状态', '初审人', '复核人', '申请时间'],
    rows.value.map((row) => [
      row.withdrawNo,
      row.userNickname || `#${row.userId}`,
      money(row.amount),
      statusMeta(WITHDRAW_STATUS, row.status).label,
      row.firstReviewName || '',
      row.secondReviewName || '',
      fmtDateTime(row.createdAt)
    ])
  )
}

onMounted(() => {
  load()
  loadCounts()
})
</script>
