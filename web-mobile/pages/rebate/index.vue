<script setup lang="ts">
import type { RebateDto, WalletSummaryDto } from '~/types/api'
import { toRebate, toWallet } from '~/utils/adapters'
import { PLATFORM, REBATE_STATUS } from '~/utils/constants'
import type { RebateStatus } from '~/types/api'

type TabKey = 'all' | 'pending' | 'settled' | 'estimated' | 'invalid'

const TABS: { key: TabKey, label: string }[] = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待确认' },
  { key: 'settled', label: '已结算' },
  { key: 'estimated', label: '预估' },
  { key: 'invalid', label: '失效' }
]

const TAB_STATUS: Record<TabKey, RebateStatus[]> = {
  all: [],
  pending: ['PENDING', 'CONFIRMED'],
  settled: ['SETTLED', 'WITHDRAWING', 'PAID'],
  estimated: ['ESTIMATED'],
  invalid: ['INVALID', 'REVERSED']
}

const { token } = useAuth()
const tab = ref<TabKey>('all')
const wallet = ref<ReturnType<typeof toWallet> | null>(null)
const rebates = ref<ReturnType<typeof toRebate>[]>([])
const loading = ref(true)
const errorText = ref('')

onMounted(load)

async function load() {
  if (!token.value) {
    loading.value = false
    return
  }
  loading.value = true
  errorText.value = ''
  try {
    const [summary, page] = await Promise.all([
      apiGet<WalletSummaryDto>('/api/v1/rebates/summary', token.value),
      apiGet<{ records: RebateDto[] }>('/api/v1/rebates?pageSize=50', token.value)
    ])
    wallet.value = toWallet(summary)
    rebates.value = (page.records || []).map(toRebate)
  } catch (error) {
    errorText.value = (error as Error).message || '返利数据加载失败'
  } finally {
    loading.value = false
  }
}

const list = computed(() => {
  const statuses = TAB_STATUS[tab.value]
  return rebates.value
    .filter(item => (statuses.length ? statuses.includes(item.status) : true))
    .slice()
    .sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
})

const available = computed(() => wallet.value?.withdrawable || 0)
const pending = computed(() => wallet.value?.pending || 0)
const withdrawing = computed(() => wallet.value?.withdrawing || 0)
const settled = computed(() => wallet.value?.settled || 0)
const statusEntries = computed(() => Object.entries(REBATE_STATUS) as [RebateStatus, { label: string, className: string, hint: string }][])

usePageSeo({
  title: '返利中心 · 订单与提现记录',
  description: '查看联盟订单的预估、待确认、已结算与提现状态，可提现余额等于已结算减提现中。',
  path: '/rebate',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="返利中心" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <h1 class="sr-only">返利中心</h1>
        <section class="balance">
          <span class="glow" />
          <span class="k">可提现余额</span>
          <div class="v"><span>¥</span>{{ available.toFixed(2) }}</div>
          <div class="balance-row">
            <div class="bf">
              <span class="bf-v num">¥{{ pending.toFixed(2) }}</span>
              <span class="bf-k">待确认</span>
            </div>
            <div class="bf">
              <span class="bf-v num">¥{{ withdrawing.toFixed(2) }}</span>
              <span class="bf-k">提现中</span>
            </div>
            <div class="bf">
              <span class="bf-v num">¥{{ settled.toFixed(2) }}</span>
              <span class="bf-k">累计已结算</span>
            </div>
            <NuxtLink class="btn xs withdraw-btn" to="/rebate/withdraw">提现</NuxtLink>
          </div>
          <p class="mini-t balance-note">可提现 = 已结算 − 提现中；预估与待确认金额不可提现</p>
        </section>

        <div class="chip-scroll">
          <div class="chip-row" role="tablist" aria-label="按状态筛选返利订单">
            <button
              v-for="item in TABS"
              :key="item.key"
              type="button"
              class="chip"
              :class="{ on: tab === item.key }"
              role="tab"
              :aria-selected="tab === item.key"
              @click="tab = item.key"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <p v-if="errorText" class="alert warn" role="alert">
          <BaseIcon name="info" tone="orange" :size="14" />
          <span>{{ errorText }}</span>
        </p>

        <div v-if="loading" class="empty">
          <p class="h3">正在加载返利订单…</p>
        </div>

        <div v-else class="rebate-list">
          <article v-for="item in list" :key="item.id" class="card sm rebate-item">
            <div class="between">
              <div class="row gap6">
                <span :class="PLATFORM[item.platform].className">{{ PLATFORM[item.platform].label }}</span>
                <span class="mini-t muted">{{ item.createdAt }}</span>
              </div>
              <StatusPill :status="item.status" />
            </div>

            <p class="title clamp2">{{ item.title }}</p>

            <div class="between mt8">
              <div class="col">
                <span class="mini-t muted">订单金额 ¥{{ item.amount.toFixed(2) }}</span>
                <span v-if="item.orderNo" class="mini-t muted">订单号 {{ item.orderNo }}</span>
              </div>
              <div class="amount-col">
                <span class="amount num">¥{{ item.commission.toFixed(2) }}</span>
                <span class="mini-t muted">{{ item.status === 'ESTIMATED' ? '预估' : '佣金' }}</span>
              </div>
            </div>

            <p v-if="item.note" class="note-line">
              <BaseIcon name="info" tone="muted" :size="11" />
              <span class="mini-t muted">{{ item.note }}</span>
            </p>
          </article>

          <div v-if="list.length === 0" class="empty">
            <span class="art"><BaseIcon name="wallet" tone="green" :size="32" /></span>
            <p class="h3">该分类下暂无记录</p>
            <span class="tiny">从「好物」页跳转购买后，订单会在这里同步</span>
            <NuxtLink class="btn primary mt12" to="/shop">去看看好物</NuxtLink>
          </div>
        </div>

        <div class="sec">
          <h2 class="h3">状态说明</h2>
        </div>
        <div class="card rule-card">
          <div v-for="[key, meta] in statusEntries" :key="key" class="rule-row">
            <StatusPill :status="key" />
            <span class="mini-t muted grow">{{ meta.hint }}</span>
          </div>
        </div>

        <p class="disc mt12">
          返利为联盟佣金的用户分成，金额随平台政策、优惠与退货变化；
          钱包流水只追加不修改，售后冲正会新增一条反向记录。提现需完成实名与风控校验。
        </p>

        <SiteFooter />
      </div>
    </main>
  </div>
</template>
