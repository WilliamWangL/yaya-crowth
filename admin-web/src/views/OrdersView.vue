<template>
  <div>
    <div class="page-title">
      <h2>联盟订单与返利</h2>
      <span class="sub">订单归因、佣金核算与返利台账</span>
    </div>
    <p class="page-desc">无法归因的订单可人工匹配用户并生成待确认返利；已结算订单如需调整请走财务冲正流程。</p>

    <div class="flex-between mb-12">
      <div class="tab-pills">
        <button type="button" class="tab-pill" :class="{ on: tab === 'orders' }" @click="switchTab('orders')">
          联盟订单
        </button>
        <button type="button" class="tab-pill" :class="{ on: tab === 'rebates' }" @click="switchTab('rebates')">
          返利台账
        </button>
      </div>
      <span class="hint small muted">归因标识 clk_id 保留 30 天，超期订单将进入无法归因队列</span>
    </div>

    <template v-if="tab === 'orders'">
      <div class="mini-stats">
        <div class="mini-stat">
          <div class="k">待确认订单</div>
          <div class="v">{{ stats.pendingOrders }}</div>
          <div class="s">联盟侧尚未确认佣金</div>
        </div>
        <div class="mini-stat">
          <div class="k">本月有效佣金</div>
          <div class="v">{{ money(stats.monthCommission) }}</div>
          <div class="s">已确认与已结算订单合计</div>
        </div>
        <div class="mini-stat">
          <div class="k">无法归因订单</div>
          <div class="v">{{ stats.unattributed }}</div>
          <div class="s">点击标识缺失或超期</div>
        </div>
      </div>

      <div class="filters">
        <el-select v-model="orderFilters.platform" size="small" style="width: 118px" @change="searchOrders">
          <el-option label="全部平台" value="ALL" />
          <el-option v-for="item in platforms" :key="item.code" :label="item.name" :value="item.code" />
        </el-select>
        <el-select v-model="orderFilters.status" size="small" style="width: 122px" @change="searchOrders">
          <el-option label="全部状态" value="ALL" />
          <el-option label="预估中" value="ESTIMATED" />
          <el-option label="待确认" value="PENDING" />
          <el-option label="已确认" value="CONFIRMED" />
          <el-option label="已结算" value="SETTLED" />
          <el-option label="已冲正" value="REVERSED" />
          <el-option label="已失效" value="INVALID" />
        </el-select>
        <el-input
          v-model="orderFilters.q"
          size="small"
          style="width: 220px"
          placeholder="搜索订单号或商品标题"
          clearable
          @keyup.enter="searchOrders"
          @clear="searchOrders"
        />
        <el-button size="small" type="primary" @click="searchOrders">查询</el-button>
        <el-button size="small" @click="resetOrders">重置</el-button>
        <span class="spacer"></span>
        <span class="hint">共 {{ orderTotal }} 笔订单</span>
      </div>

      <div class="table-panel">
        <el-table v-loading="orderLoading" :data="orderRows" size="small" style="width: 100%">
          <el-table-column label="订单" min-width="170">
            <template #default="{ row }">
              <div class="cell-title mono">{{ row.platformOrderId }}</div>
              <div class="cell-sub mono">归因 {{ row.clickId || '缺失' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="商品" min-width="180">
            <template #default="{ row }">
              <div class="cell-title">{{ row.title }}</div>
              <div class="cell-sub">{{ row.platformName || PLATFORM_LABELS[row.platformCode] || '—' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="用户" width="120">
            <template #default="{ row }">
              <span v-if="row.unattributed" class="tag-soft orange">未归因</span>
              <span v-else>{{ row.userNickname || `#${row.userId}` }}</span>
            </template>
          </el-table-column>
          <el-table-column label="订单金额" width="96" align="right">
            <template #default="{ row }"><span class="cell-amount">{{ money(row.orderAmount) }}</span></template>
          </el-table-column>
          <el-table-column label="佣金" width="92" align="right">
            <template #default="{ row }">{{ money(row.commissionAmount) }}</template>
          </el-table-column>
          <el-table-column label="返利" width="130">
            <template #default="{ row }">
              <div v-if="row.rebateAmount !== null" class="money-orange">{{ money(row.rebateAmount) }}</div>
              <div v-if="row.rebateStatus" class="cell-sub">
                {{ statusMeta(REBATE_STATUS, row.rebateStatus).label }}
              </div>
              <span v-else class="cell-muted">—</span>
            </template>
          </el-table-column>
          <el-table-column label="订单状态" width="94">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(ORDER_STATUS, row.status).type">
                {{ statusMeta(ORDER_STATUS, row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="下单时间" width="126">
            <template #default="{ row }">{{ fmtShort(row.orderedAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="132" class-name="col-actions">
            <template #default="{ row }">
              <el-button
                v-if="row.unattributed && ['PENDING', 'CONFIRMED'].includes(row.status)"
                size="small"
                text
                type="primary"
                @click="openAttribute(row)"
              >
                人工匹配
              </el-button>
              <el-button
                v-if="!['REVERSED', 'INVALID'].includes(row.status)"
                size="small"
                text
                type="warning"
                @click="reverse(row)"
              >
                冲正
              </el-button>
              <span
                v-if="row.unattributed && !['PENDING', 'CONFIRMED'].includes(row.status) && ['REVERSED', 'INVALID'].includes(row.status)"
                class="cell-muted"
              >
                —
              </span>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-hint">没有符合条件的联盟订单</div>
          </template>
        </el-table>
        <div class="pager">
          <el-pagination
            v-model:current-page="orderPage"
            small
            layout="total, prev, pager, next"
            :total="orderTotal"
            :page-size="orderPageSize"
            @current-change="loadOrders"
          />
        </div>
      </div>
    </template>

    <template v-else>
      <div class="panel panel-pad mb-12">
        <div class="flex-between">
          <div class="hint-strong">返利汇总（按状态）</div>
          <span class="small muted">合计 {{ money(rebateTotalAmount) }}</span>
        </div>
        <div class="chip-row mt-12">
          <span v-for="item in rebateSummary" :key="item.status" class="pill" :class="rebatePill(item.status)">
            <span class="dot"></span>{{ statusMeta(REBATE_STATUS, item.status).label }}
            <b style="margin-left: 4px">{{ money(item.amount) }}</b>
          </span>
          <span v-if="!rebateSummary.length" class="small muted">暂无返利数据</span>
        </div>
      </div>

      <div class="filters">
        <el-select v-model="rebateFilters.status" size="small" style="width: 132px" @change="searchRebates">
          <el-option label="全部状态" value="ALL" />
          <el-option
            v-for="(meta, code) in REBATE_STATUS"
            :key="code"
            :label="meta.label"
            :value="code"
          />
        </el-select>
        <el-input
          v-model="rebateFilters.q"
          size="small"
          style="width: 220px"
          placeholder="搜索商品标题或订单号"
          clearable
          @keyup.enter="searchRebates"
          @clear="searchRebates"
        />
        <el-button size="small" type="primary" @click="searchRebates">查询</el-button>
        <el-button size="small" @click="resetRebates">重置</el-button>
        <span class="spacer"></span>
        <span class="hint">共 {{ rebatePageTotal }} 条返利</span>
      </div>

      <div class="table-panel">
        <el-table v-loading="rebateLoading" :data="rebateRows" size="small" style="width: 100%">
          <el-table-column label="用户" width="120">
            <template #default="{ row }">{{ row.userNickname || `#${row.userId}` }}</template>
          </el-table-column>
          <el-table-column label="平台" width="84">
            <template #default="{ row }">
              <el-tag size="small" :type="PLATFORM_TAG[row.platformCode] || 'info'">
                {{ PLATFORM_LABELS[row.platformCode] || row.platformCode || '—' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="订单号" min-width="160">
            <template #default="{ row }"><span class="mono">{{ row.platformOrderId }}</span></template>
          </el-table-column>
          <el-table-column label="商品" min-width="190">
            <template #default="{ row }">{{ row.title }}</template>
          </el-table-column>
          <el-table-column label="订单金额" width="96" align="right">
            <template #default="{ row }">{{ money(row.orderAmount) }}</template>
          </el-table-column>
          <el-table-column label="返利金额" width="96" align="right">
            <template #default="{ row }"><span class="money-orange">{{ money(row.amount) }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="94">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(REBATE_STATUS, row.status).type">
                {{ statusMeta(REBATE_STATUS, row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="可用时间" width="126">
            <template #default="{ row }">{{ fmtShort(row.availableAt) }}</template>
          </el-table-column>
          <el-table-column label="创建时间" width="126">
            <template #default="{ row }">{{ fmtShort(row.createdAt) }}</template>
          </el-table-column>
          <template #empty>
            <div class="empty-hint">没有符合条件的返利记录</div>
          </template>
        </el-table>
        <div class="pager">
          <el-pagination
            v-model:current-page="rebatePage"
            small
            layout="total, prev, pager, next"
            :total="rebatePageTotal"
            :page-size="rebatePageSize"
            @current-change="loadRebates"
          />
        </div>
      </div>
    </template>

    <el-dialog v-model="attributeVisible" title="人工匹配订单" width="480px" destroy-on-close>
      <div v-if="attributeTarget">
        <div class="flex-between mb-12">
          <div>
            <div class="cell-title mono">{{ attributeTarget.platformOrderId }}</div>
            <div class="cell-sub">{{ attributeTarget.title }}</div>
          </div>
          <span class="money-strong">{{ money(attributeTarget.orderAmount) }}</span>
        </div>
        <div class="alert-line blue">
          <el-icon><InfoFilled /></el-icon>
          <span>匹配后将生成一笔待确认返利并计入用户钱包待确认金额，请确认用户身份后再提交。</span>
        </div>
        <el-form label-width="86px">
          <el-form-item label="用户 ID" required>
            <el-input-number v-model="attributeForm.userId" :min="1" :step="1" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="返利金额" required>
            <el-input-number
              v-model="attributeForm.amount"
              :min="0.01"
              :precision="2"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
            <div class="review-hint" style="margin-bottom: 0">默认取订单佣金绝对值，可按实际情况调整。</div>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="attributeVisible = false">取消</el-button>
        <el-button type="primary" :loading="attributeSubmitting" @click="submitAttribute">确认匹配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import {
  fmtShort,
  money,
  ORDER_STATUS,
  PLATFORM_LABELS,
  PLATFORM_TAG,
  REBATE_STATUS,
  statusMeta
} from '../utils'

const route = useRoute()
const tab = ref('orders')
const platforms = ref([])

const stats = reactive({ pendingOrders: 0, monthCommission: 0, unattributed: 0 })

const orderFilters = reactive({ platform: 'ALL', status: 'ALL', q: '' })
const orderRows = ref([])
const orderTotal = ref(0)
const orderPage = ref(1)
const orderPageSize = 10
const orderLoading = ref(false)

const rebateFilters = reactive({ status: 'ALL', q: '' })
const rebateRows = ref([])
const rebatePageTotal = ref(0)
const rebatePage = ref(1)
const rebatePageSize = 10
const rebateLoading = ref(false)
const rebateSummary = ref([])
const rebateTotalAmount = computed(() =>
  rebateSummary.value.reduce((sum, item) => sum + Number(item.amount || 0), 0)
)

const attributeVisible = ref(false)
const attributeTarget = ref(null)
const attributeSubmitting = ref(false)
const attributeForm = reactive({ userId: null, amount: 0 })

function rebatePill(status) {
  if (status === 'SETTLED' || status === 'PAID') return 'green'
  if (status === 'PENDING' || status === 'WITHDRAWING' || status === 'CONFIRMED') return 'orange'
  if (status === 'REVERSED' || status === 'INVALID') return 'red'
  return ''
}

async function loadPlatforms() {
  try {
    platforms.value = (await api.platforms()) || []
  } catch (e) {
    // 平台字典失败不影响列表
  }
}

async function loadStats() {
  try {
    const [dashboard, pendingPage] = await Promise.all([
      api.dashboard(),
      api.orders({ status: 'PENDING', page: 1, pageSize: 1 })
    ])
    stats.pendingOrders = pendingPage.total || 0
    stats.monthCommission = dashboard.stats.monthCommission
    stats.unattributed = dashboard.stats.unattributedOrders
  } catch (e) {
    // 统计失败不阻塞列表
  }
}

async function loadOrders() {
  orderLoading.value = true
  try {
    const data = await api.orders({
      platform: orderFilters.platform,
      status: orderFilters.status,
      q: orderFilters.q,
      page: orderPage.value,
      pageSize: orderPageSize
    })
    orderRows.value = data.records || []
    orderTotal.value = data.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    orderLoading.value = false
  }
}

async function loadRebates() {
  rebateLoading.value = true
  try {
    const [pageData, summary] = await Promise.all([
      api.rebates({
        status: rebateFilters.status,
        q: rebateFilters.q,
        page: rebatePage.value,
        pageSize: rebatePageSize
      }),
      api.rebateSummary()
    ])
    rebateRows.value = pageData.records || []
    rebatePageTotal.value = pageData.total || 0
    rebateSummary.value = (summary || []).filter((item) => Number(item.amount) > 0)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    rebateLoading.value = false
  }
}

function searchOrders() {
  orderPage.value = 1
  Promise.all([loadOrders(), loadStats()])
}

function resetOrders() {
  orderFilters.platform = 'ALL'
  orderFilters.status = 'ALL'
  orderFilters.q = ''
  searchOrders()
}

function searchRebates() {
  rebatePage.value = 1
  loadRebates()
}

function resetRebates() {
  rebateFilters.status = 'ALL'
  rebateFilters.q = ''
  searchRebates()
}

function switchTab(next) {
  tab.value = next
  if (next === 'orders') {
    loadOrders()
    loadStats()
  } else {
    loadRebates()
  }
}

function openAttribute(row) {
  attributeTarget.value = row
  attributeForm.userId = null
  attributeForm.amount = Math.abs(Number(row.commissionAmount || 0)) || 0.01
  attributeVisible.value = true
}

async function submitAttribute() {
  if (!attributeTarget.value) return
  if (!attributeForm.userId) {
    ElMessage.warning('请输入用户 ID')
    return
  }
  if (!attributeForm.amount || attributeForm.amount <= 0) {
    ElMessage.warning('返利金额需大于 0')
    return
  }
  attributeSubmitting.value = true
  try {
    await api.attributeOrder(attributeTarget.value.id, attributeForm.userId, attributeForm.amount)
    ElMessage.success('已生成待确认返利并计入用户钱包')
    attributeVisible.value = false
    await Promise.all([loadOrders(), loadStats()])
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    attributeSubmitting.value = false
  }
}

async function reverse(row) {
  try {
    const { value } = await ElMessageBox.prompt(
      `确认冲正订单 ${row.platformOrderId}？冲正后返利将扣回，用户钱包待确认金额同步减少。`,
      '订单冲正',
      {
        type: 'warning',
        confirmButtonText: '确认冲正',
        cancelButtonText: '取消',
        inputType: 'textarea',
        inputPlaceholder: '冲正原因（可选），例如：联盟侧退款',
        inputValidator: () => true
      }
    )
    await api.reverseOrder(row.id, value || '')
    ElMessage.success('订单已冲正')
    await Promise.all([loadOrders(), loadStats()])
    if (tab.value === 'rebates') loadRebates()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') {
      ElMessage.error(e.message || '冲正失败')
    }
  }
}

watch(
  () => route.query.q,
  (value) => {
    if (typeof value === 'string' && value) {
      tab.value = 'orders'
      orderFilters.q = value
      orderPage.value = 1
      loadOrders()
      loadStats()
    }
  }
)

onMounted(async () => {
  if (typeof route.query.q === 'string' && route.query.q) {
    orderFilters.q = route.query.q
  }
  await loadPlatforms()
  await Promise.all([loadOrders(), loadStats()])
})
</script>
