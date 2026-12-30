<script setup lang="ts">
import type { MemberOrderDto, MembershipDto, PlanDto, WalletSummaryDto } from '~/types/api'
import { toWallet } from '~/utils/adapters'
import { ageText } from '~/utils/date'

const { isAuthed, token, user, fetchMe, logout } = useAuth()
const { babies, currentBaby, babyRecords, ensureLoaded } = useSession()

const wallet = ref<ReturnType<typeof toWallet> | null>(null)
const plans = ref<PlanDto[]>([])
const membership = ref<MembershipDto | null>(null)
const planOpen = ref(false)
const selectedPlan = ref<number | null>(null)
const ordering = ref(false)
const notice = ref('')

onMounted(async () => {
  await ensureLoaded()
  if (!token.value) return
  fetchMe()
  try {
    wallet.value = toWallet(await apiGet<WalletSummaryDto>('/api/v1/rebates/summary', token.value))
  } catch (error) {
    wallet.value = null
  }
})

const settled = computed(() => wallet.value?.settled || 0)
const pending = computed(() => wallet.value?.pending || 0)
const withdrawing = computed(() => wallet.value?.withdrawing || 0)
const available = computed(() => wallet.value?.withdrawable || 0)
const displayName = computed(() => user.value?.nickname || '芽芽用户')
const latestRecord = computed(() => babyRecords.value[babyRecords.value.length - 1])

async function openPlans() {
  if (!isAuthed.value || !token.value) {
    await navigateTo('/login?redirect=/mine')
    return
  }
  planOpen.value = true
  if (!plans.value.length) {
    try {
      plans.value = await apiGet<PlanDto[]>('/api/v1/membership/plans', token.value)
      selectedPlan.value = plans.value[0]?.id ?? null
    } catch (error) {
      plans.value = []
    }
  }
  try {
    membership.value = await apiGet<MembershipDto>('/api/v1/membership/me', token.value)
  } catch (error) {
    membership.value = null
  }
}

async function subscribe() {
  if (selectedPlan.value == null || !token.value || ordering.value) return
  ordering.value = true
  notice.value = ''
  try {
    const order = await apiPost<MemberOrderDto>('/api/v1/membership/orders', { planId: selectedPlan.value }, { token: token.value })
    planOpen.value = false
    notice.value = `订单 ${order.orderNo} 已创建，金额 ¥${Number(order.amount).toFixed(2)}。支付能力接入后即可完成付款并自动开通权益。`
  } catch (error) {
    notice.value = (error as Error).message || '开通失败，请稍后重试'
  } finally {
    ordering.value = false
  }
}

async function handleLogout() {
  logout()
  await navigateTo('/')
}

usePageSeo({
  title: '我的 · 宝宝档案与返利余额',
  description: '查看宝宝档案、成长记录数量、可提现余额与会员权益，管理隐私与数据。',
  path: '/mine',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="我的" align="left">
      <template #right>
        <NuxtLink class="nav-btn" to="/standards" aria-label="隐私与数据说明">
          <BaseIcon name="gear" tone="muted" :size="19" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <section class="profile">
          <span class="ava lg">{{ displayName.slice(0, 1) }}</span>
          <div class="grow">
            <div class="row gap6">
              <h1 class="h2">{{ displayName }}</h1>
              <span class="tag grey">免费版</span>
            </div>
            <p class="mini-t muted mt2">
              {{ isAuthed ? `已登录 · ${babies.length} 个宝宝档案` : '游客模式 · 登录后同步数据' }}
            </p>
          </div>
          <NuxtLink v-if="!isAuthed" class="btn xs primary" to="/login?redirect=/mine">登录</NuxtLink>
        </section>

        <NuxtLink v-if="currentBaby" class="baby-strip" to="/baby/edit">
          <span class="ava sm">{{ currentBaby.name.slice(0, 1) }}</span>
          <div class="grow">
            <div class="row gap6">
              <h2 class="h3">{{ currentBaby.name }}</h2>
              <span class="tag green">{{ ageText(currentBaby.birthday) }}</span>
            </div>
            <p class="mini-t muted">
              {{ babyRecords.length }} 条成长记录 · 最近 {{ latestRecord ? latestRecord.date : '暂无' }}
            </p>
          </div>
          <BaseIcon name="chev" tone="muted" :size="15" />
        </NuxtLink>
        <NuxtLink v-else class="baby-strip" to="/baby/edit">
          <span class="ava sm">宝</span>
          <div class="grow">
            <h2 class="h3">创建宝宝档案</h2>
            <p class="mini-t muted">填写小名、性别与出生日期，开始记录成长</p>
          </div>
          <BaseIcon name="chev" tone="muted" :size="15" />
        </NuxtLink>

        <section class="balance">
          <span class="glow" />
          <div class="between">
            <span class="k">可提现（已结算 - 提现中）</span>
            <NuxtLink class="balance-help" to="/rebate">
              <span>明细</span>
              <BaseIcon name="chev" tone="white" :size="11" />
            </NuxtLink>
          </div>
          <div class="v"><span>¥</span>{{ available.toFixed(2) }}</div>
          <div class="balance-foot">
            <div class="bf">
              <span class="bf-v num">¥{{ pending.toFixed(2) }}</span>
              <span class="bf-k">待确认</span>
            </div>
            <div class="bf">
              <span class="bf-v num">¥{{ withdrawing.toFixed(2) }}</span>
              <span class="bf-k">提现中</span>
            </div>
            <NuxtLink class="btn xs balance-btn" :to="isAuthed ? '/rebate/withdraw' : '/login?redirect=/rebate/withdraw'">提现</NuxtLink>
          </div>
          <p class="mini-t balance-note">累计已结算 ¥{{ settled.toFixed(2) }} · 预估金额不可提现</p>
        </section>

        <section class="member-card">
          <div class="grow">
            <div class="row gap6">
              <BaseIcon name="sparkle" tone="gold" :size="15" />
              <h2 class="h3">芽芽会员</h2>
              <span class="tag gold">{{ membership?.active ? '已开通' : 'V1.1' }}</span>
            </div>
            <p class="mini-t member-sub">
              {{ membership?.active
                ? `权益至 ${membership.expiresAt || '—'}，续费可叠加时长`
                : '进阶曲线解读、食谱计划与专属客服；不含任何医疗诊断承诺' }}
            </p>
          </div>
          <button type="button" class="btn xs line" @click="openPlans">
            {{ membership?.active ? '续费' : '了解' }}
          </button>
        </section>

        <p v-if="notice" class="alert info mt12" role="status">
          <BaseIcon name="info" tone="green" :size="14" />
          <span>{{ notice }}</span>
        </p>

        <div class="sec">
          <h2 class="h3">我的服务</h2>
        </div>
        <div class="card cell-card">
          <NuxtLink class="cell" to="/baby/edit">
            <span class="ic"><BaseIcon name="user" tone="green" :size="17" /></span>
            <span class="grow">
              <span class="t">宝宝档案</span>
              <span class="s">出生信息、性别与关系</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <NuxtLink class="cell" to="/rebate">
            <span class="ic warm"><BaseIcon name="wallet" tone="orange" :size="17" /></span>
            <span class="grow">
              <span class="t">返利中心</span>
              <span class="s">订单、结算与提现记录</span>
            </span>
            <span class="end"><span class="mini-t">¥{{ available.toFixed(2) }}</span><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <NuxtLink class="cell" to="/growth">
            <span class="ic blue"><BaseIcon name="growth" tone="green" :size="17" /></span>
            <span class="grow">
              <span class="t">成长记录</span>
              <span class="s">曲线、百分位与历史测量</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <NuxtLink class="cell" to="/food">
            <span class="ic grey"><BaseIcon name="heart" tone="muted" :size="17" /></span>
            <span class="grow">
              <span class="t">辅食食谱与收藏</span>
              <span class="s">按月龄筛选，登录后可收藏</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
        </div>

        <div class="sec">
          <h2 class="h3">设置与支持</h2>
        </div>
        <div class="card cell-card">
          <NuxtLink class="cell" to="/standards">
            <span class="ic"><BaseIcon name="shield" tone="green" :size="17" /></span>
            <span class="grow">
              <span class="t">隐私与数据</span>
              <span class="s">公开标准、数据用途与授权说明</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <button v-if="isAuthed" type="button" class="cell" @click="handleLogout">
            <span class="ic grey"><BaseIcon name="lock" tone="muted" :size="17" /></span>
            <span class="grow">
              <span class="t">退出登录</span>
              <span class="s">清除本机登录态，成长数据仍保留在服务端</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </button>
        </div>

        <p class="disclosure">
          成长与喂养内容仅供参考，不构成医疗诊断或治疗建议；如有健康问题请咨询专业医生。
        </p>

        <SiteFooter />
      </div>
    </main>

    <BottomSheet :open="planOpen" title="选择会员套餐" @close="planOpen = false">
      <p v-if="plans.length === 0" class="tiny muted">套餐加载中，请稍后重试</p>
      <button
        v-for="plan in plans"
        :key="plan.id"
        type="button"
        class="card sm plan-option"
        :class="{ on: selectedPlan === plan.id }"
        @click="selectedPlan = plan.id"
      >
        <span class="between">
          <span class="grow">
            <span class="row gap6">
              <span class="h3">{{ plan.name }}</span>
              <span class="tag gold">{{ plan.periodMonths }} 个月</span>
            </span>
            <span class="tags mt6">
              <span v-for="benefit in plan.benefits" :key="benefit" class="tag grey">{{ benefit }}</span>
            </span>
          </span>
          <span class="num plan-price">¥{{ Number(plan.price).toFixed(2) }}</span>
        </span>
      </button>
      <p class="disc mt10">支付能力接入微信支付后开启；当前创建待支付订单用于联调，不会扣款。</p>
      <template #footer>
        <button type="button" class="btn primary block" :class="{ disabled: ordering }" @click="subscribe">
          {{ ordering ? '创建订单中…' : '立即开通' }}
        </button>
      </template>
    </BottomSheet>
  </div>
</template>
