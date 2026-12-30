<template>
  <div v-loading="loading">
    <div class="flex-between">
      <div>
        <div class="page-title">
          <h2>运营数据概览</h2>
          <span class="sub">数据截至 {{ fmtShort(data?.generatedAt) }}</span>
        </div>
        <p class="page-desc">今日活跃、联盟点击与佣金表现，以及需要处理的审核与对账事项。</p>
      </div>
      <el-button size="small" :loading="loading" @click="load">
        <el-icon><Refresh /></el-icon>&nbsp;刷新数据
      </el-button>
    </div>

    <div class="kpis">
      <div class="kpi">
        <div class="k"><el-icon><User /></el-icon>今日活跃用户</div>
        <div class="v">{{ stats.activeUsersToday ?? '—' }}</div>
        <div class="d up">累计用户 {{ stats.userCount ?? 0 }} 位</div>
      </div>
      <div class="kpi">
        <div class="k"><el-icon><Avatar /></el-icon>宝宝档案</div>
        <div class="v">{{ stats.babyCount ?? '—' }}</div>
        <div class="d">累计成长记录 {{ stats.growthCount ?? 0 }} 条</div>
      </div>
      <div class="kpi">
        <div class="k"><el-icon><Pointer /></el-icon>今日联盟点击</div>
        <div class="v">{{ stats.clickToday ?? '—' }}</div>
        <div class="d">近 7 日合计 {{ clickTotal }} 次</div>
      </div>
      <div class="kpi">
        <div class="k"><el-icon><Coin /></el-icon>本月有效佣金</div>
        <div class="v">{{ money(stats.monthCommission) }}</div>
        <div class="d">今日已结算 {{ money(stats.paidToday) }}</div>
      </div>
    </div>

    <div class="grid-2 mb-12">
      <div class="panel">
        <div class="panel-head">
          <h3>近 7 日趋势</h3>
          <div class="r">成长记录 / 联盟点击 / 联盟订单</div>
        </div>
        <div class="chart-wrap">
          <svg class="trend-chart" viewBox="0 0 620 170" preserveAspectRatio="none">
            <line v-for="line in gridLines" :key="line.y" x1="26" :y1="line.y" x2="610" :y2="line.y"
                  stroke="#F1EDE3" stroke-width="1" />
            <polyline :points="points('growth')" fill="none" stroke="#5FB98A" stroke-width="2"
                      stroke-linecap="round" stroke-linejoin="round" />
            <polyline :points="points('clicks')" fill="none" stroke="#FF9F62" stroke-width="2"
                      stroke-linecap="round" stroke-linejoin="round" />
            <polyline :points="points('orders')" fill="none" stroke="#C9C4B6" stroke-width="2"
                      stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <div class="chart-x">
            <span v-for="point in trend" :key="point.date">{{ point.date.slice(5) }}</span>
          </div>
        </div>
        <div class="legend">
          <span><i class="g"></i>成长记录</span>
          <span><i class="o"></i>联盟点击</span>
          <span><i class="d"></i>联盟订单</span>
        </div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h3>待处理事项</h3>
          <div class="r">点击直达处理页</div>
        </div>
        <div
          v-for="todo in todos"
          :key="todo.label"
          class="todo-row"
          style="cursor: pointer"
          @click="go(todo)"
        >
          <span class="t" :class="{ done: !todo.count }"></span>
          <div>
            <div class="nm">{{ todo.label }}</div>
            <div class="s">{{ todo.hint }}</div>
          </div>
          <div class="n" :class="{ ok: !todo.count }">{{ todo.count ? todo.count : '已清空' }}</div>
        </div>
      </div>
    </div>

    <div class="grid-3 mb-12">
      <div class="panel" style="grid-column: span 2">
        <div class="panel-head">
          <h3>内容审核队列</h3>
          <div class="r">
            <el-button v-if="canRecipes" size="small" text type="primary" @click="go({ name: 'recipes' })">进入审核队列</el-button>
          </div>
        </div>
        <el-table v-if="canRecipes" :data="queue" size="small" style="width: 100%">
          <el-table-column label="食谱" min-width="200">
            <template #default="{ row }">
              <div class="cell-title">{{ row.title }}</div>
              <div class="cell-sub">{{ row.subtitle || '—' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="月龄" width="80">
            <template #default="{ row }">{{ row.monthsMin }} 月+</template>
          </el-table-column>
          <el-table-column label="过敏原" min-width="140">
            <template #default="{ row }">
              <div class="tag-gap">
                <el-tag v-for="item in row.allergens" :key="item" size="small" type="danger">{{ item }}</el-tag>
                <span v-if="!row.allergens?.length" class="cell-muted">无</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="130">
            <template #default="{ row }">{{ fmtShort(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="statusMeta(RECIPE_STATUS, row.status).type">
                {{ statusMeta(RECIPE_STATUS, row.status).label }}
              </el-tag>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-hint">当前没有待审核的食谱，保持得不错。</div>
          </template>
        </el-table>
        <div v-else class="empty-hint">当前角色无食谱审核权限，队列仅对内容运营与超管可见。</div>
      </div>

      <div class="panel">
        <div class="panel-head">
          <h3>返利状态分布</h3>
          <div class="r">按金额汇总</div>
        </div>
        <div v-if="distribution.length" style="padding-bottom: 8px">
          <div v-for="item in distribution" :key="item.status" class="kv-row">
            <span class="pill" :class="rebatePill(item.status)">
              <span class="dot"></span>{{ statusMeta(REBATE_STATUS, item.status).label }}
            </span>
            <span class="v">{{ money(item.amount) }}</span>
          </div>
        </div>
        <div v-else class="empty-hint">暂无返利数据</div>
        <div class="panel-head" style="border-top: 1px dashed var(--line); margin-top: 6px">
          <h3>系统状态</h3>
          <div class="r">
            <span class="pill" :class="health === 'UP' ? 'green' : 'red'">
              <span class="dot"></span>{{ health === 'UP' ? '运行正常' : health }}
            </span>
          </div>
        </div>
        <div class="kv-row">
          <span class="muted">接口服务</span>
          <span class="v">/actuator/health</span>
        </div>
        <div class="kv-row">
          <span class="muted">当前环境</span>
          <span class="v">演示环境</span>
        </div>
        <div class="kv-row">
          <span class="muted">鉴权方式</span>
          <span class="v">JWT · 管理端身份</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { hasPerm } from '../store'
import { fmtShort, money, REBATE_STATUS, RECIPE_STATUS, statusMeta } from '../utils'

const router = useRouter()
const loading = ref(true)
const data = ref(null)
const queue = ref([])
const health = ref('CHECKING')
const canRecipes = computed(() => hasPerm('recipes'))

const stats = computed(() => data.value?.stats || {})
const trend = computed(() => data.value?.trend || [])
const distribution = computed(() =>
  (data.value?.rebateDistribution || []).filter((item) => Number(item.amount) > 0)
)

const clickTotal = computed(() => trend.value.reduce((sum, item) => sum + Number(item.clicks || 0), 0))

const maxTrend = computed(() => {
  const values = trend.value.flatMap((item) => [item.growth, item.clicks, item.orders])
  return Math.max(1, ...values.map(Number))
})

const gridLines = computed(() => [34, 74, 114, 154].map((y) => ({ y })))

const todos = computed(() => [
  { label: '待审核食谱', hint: '含需补充后重新提交', count: Number(stats.value.pendingRecipes || 0), name: 'recipes', query: { status: 'PENDING_REVIEW' } },
  { label: '需补充食谱', hint: '等待内容运营补充信息', count: Number(stats.value.needsInfoRecipes || 0), name: 'recipes', query: { status: 'NEEDS_INFO' } },
  { label: '待复核提现', hint: '初审通过，等待第二人复核', count: Number(stats.value.pendingWithdrawals || 0), name: 'withdrawals', query: { status: 'REVIEWED' } },
  { label: '无法归因订单', hint: '需要人工匹配用户', count: Number(stats.value.unattributedOrders || 0), name: 'orders', query: {} },
  { label: '待审核商品', hint: '推广位商品等待上架确认', count: Number(stats.value.pendingProducts || 0), name: 'products', query: { status: 'PENDING_REVIEW' } },
  { label: '在推商品', hint: '当前推广位在线商品', count: Number(stats.value.onShelfProducts || 0), name: 'products', query: { status: 'ON_SHELF' }, done: true }
].filter((todo) => hasPerm(todo.name)))

function points(key) {
  const list = trend.value
  if (!list.length) return ''
  const left = 26
  const right = 10
  const width = 620
  const top = 30
  const height = 124
  return list
    .map((item, index) => {
      const x = left + (index * (width - left - right)) / Math.max(1, list.length - 1)
      const y = top + height - (Number(item[key] || 0) / maxTrend.value) * height
      return `${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
}

function rebatePill(status) {
  if (status === 'SETTLED' || status === 'PAID') return 'green'
  if (status === 'PENDING' || status === 'WITHDRAWING' || status === 'CONFIRMED') return 'orange'
  if (status === 'REVERSED' || status === 'INVALID') return 'red'
  return ''
}

function go(target) {
  if (!hasPerm(target.name)) {
    ElMessage.warning('当前角色无该模块权限')
    return
  }
  router.push({ name: target.name, query: target.query || {} })
}

async function load() {
  loading.value = true
  try {
    const [dashboard, recipePage] = await Promise.all([
      api.dashboard(),
      canRecipes.value ? api.recipes({ status: 'PENDING_REVIEW', page: 1, pageSize: 5 }) : Promise.resolve(null)
    ])
    data.value = dashboard
    queue.value = recipePage?.records || []
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
  checkHealth()
}

async function checkHealth() {
  try {
    const response = await fetch('/actuator/health')
    const payload = await response.json()
    health.value = payload.status || 'DOWN'
  } catch (e) {
    health.value = 'DOWN'
  }
}

onMounted(load)
</script>
