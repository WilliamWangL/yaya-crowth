<script setup lang="ts">
import type { WalletSummaryDto, WithdrawDto } from '~/types/api'
import { toWallet } from '~/utils/adapters'
import { money } from '~/utils/constants'

const { token } = useAuth()
const wallet = ref<ReturnType<typeof toWallet> | null>(null)
const amount = ref('')
const submitting = ref(false)
const errorText = ref('')
const done = ref<WithdrawDto | null>(null)

onMounted(async () => {
  if (!token.value) return
  try {
    wallet.value = toWallet(await apiGet<WalletSummaryDto>('/api/v1/rebates/summary', token.value))
  } catch (error) {
    wallet.value = null
  }
})

const available = computed(() => wallet.value?.withdrawable || 0)
const minWithdraw = computed(() => wallet.value?.minWithdraw || 1)
const numeric = computed(() => Number(amount.value))
const canSubmit = computed(() => !submitting.value && !!amount.value && numeric.value >= minWithdraw.value && numeric.value <= available.value)

function fillAll() {
  amount.value = Math.max(0, available.value).toFixed(2)
}

async function submit() {
  if (!token.value) return
  const value = Number(amount.value)
  if (!amount.value || Number.isNaN(value) || value < minWithdraw.value) {
    errorText.value = `单次提现最低 ${minWithdraw.value} 元`
    return
  }
  if (value > available.value) {
    errorText.value = '超出可提现余额'
    return
  }
  submitting.value = true
  errorText.value = ''
  try {
    done.value = await apiPost<WithdrawDto>(
      '/api/v1/withdrawals',
      { amount: value, method: 'WECHAT', accountToken: 'wechat-wallet' },
      { token: token.value, headers: { 'Idempotency-Key': `web-${Date.now()}` } }
    )
    wallet.value = toWallet(await apiGet<WalletSummaryDto>('/api/v1/rebates/summary', token.value))
  } catch (error) {
    errorText.value = (error as Error).message || '提交失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

usePageSeo({
  title: '提现 · 结算佣金到微信零钱',
  description: '提交提现申请，仅已结算佣金可提现，审核通过后打入微信零钱。',
  path: '/rebate/withdraw',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="提现" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <h1 class="sr-only">申请提现</h1>
        <section v-if="done" class="card">
          <h2 class="h3">提现申请已提交</h2>
          <p class="tiny sub mt6">
            提现单号 {{ done.withdrawalNo }}，金额 ¥{{ money(done.amount) }}，当前状态 {{ done.status }}。
            审核通过后通常 T+1 个工作日到账，期间金额冻结在「提现中」。
          </p>
          <div class="row gap10 mt12">
            <NuxtLink class="btn primary grow" to="/rebate">返回返利中心</NuxtLink>
            <button type="button" class="btn line" @click="done = null; amount = ''">继续提现</button>
          </div>
        </section>

        <template v-else>
          <section class="withdraw-card">
            <span class="mini-t muted">提现金额</span>
            <div class="amount-row">
              <span class="cny">¥</span>
              <input
                v-model="amount"
                class="amount-input"
                type="text"
                inputmode="decimal"
                placeholder="0.00"
                autocomplete="off"
                aria-label="提现金额"
              >
              <button type="button" class="all" @click="fillAll">全部提现</button>
            </div>
            <div class="between">
              <span class="mini-t muted">可提现 ¥{{ available.toFixed(2) }}</span>
              <span class="mini-t muted">单次最低 ¥{{ minWithdraw.toFixed(2) }}</span>
            </div>
          </section>

          <div class="card method-card">
            <div class="between">
              <div class="row gap10">
                <span class="ic"><BaseIcon name="wallet" tone="green" :size="18" /></span>
                <div>
                  <h2 class="h3">微信零钱</h2>
                  <span class="mini-t muted">实时到账（审核通过后）</span>
                </div>
              </div>
              <span class="radio-on"><BaseIcon name="check" tone="white" :size="11" /></span>
            </div>
          </div>

          <p class="label">提现说明</p>
          <div class="card rule-card">
            <div class="r"><span class="idx">1</span><span class="tiny">提现申请提交后进入审核，通常 T+1 个工作日到账；审核期间金额冻结在「提现中」。</span></div>
            <div class="r"><span class="idx">2</span><span class="tiny">仅「已结算」佣金可提现，预估与待确认金额不计入余额。</span></div>
            <div class="r"><span class="idx">3</span><span class="tiny">单笔超过 200 元需完成实名认证与风控校验，必要时需人工复核。</span></div>
            <div class="r"><span class="idx">4</span><span class="tiny">若订单发生退款或售后，对应佣金将追加冲正记录，已提现金额可能从后续佣金中抵扣。</span></div>
          </div>

          <p v-if="errorText" class="alert warn mt12" role="alert">
            <BaseIcon name="shield" tone="orange" :size="14" />
            <span>{{ errorText }}</span>
          </p>

          <div class="alert warn mt12">
            <BaseIcon name="shield" tone="orange" :size="14" />
            <span>提现属于资金操作，请确认微信账户为本人所有；平台不会以任何理由索要验证码或支付密码。</span>
          </div>
        </template>
      </div>
    </main>

    <div v-if="!done" class="actionbar">
      <button type="button" class="btn primary block" :class="{ disabled: !canSubmit }" @click="submit">
        {{ submitting ? '提交中…' : '确认提现' }}
      </button>
    </div>
  </div>
</template>
