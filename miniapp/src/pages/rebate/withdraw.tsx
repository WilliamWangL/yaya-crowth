import Taro from '@tarojs/taro'
import { Input, ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { withdrawableAmount } from '../../constants/rebate'
import { getState, submitWithdrawal } from '../../services/store'
import './withdraw.scss'

export default function Withdraw() {
  const state = getState()
  const settled = state.rebates.filter(r => r.status === 'SETTLED').reduce((s, r) => s + r.commission, 0)
  const available = state.wallet ? state.wallet.withdrawable : withdrawableAmount(settled, state.withdrawing)
  const minWithdraw = state.wallet ? state.wallet.minWithdraw : 1
  const [amount, setAmount] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const numeric = Number(amount)
  const canSubmit = !submitting && !!amount && !Number.isNaN(numeric) && numeric >= minWithdraw && numeric <= available

  const fillAll = () => setAmount(available.toFixed(2))

  const submit = async () => {
    const value = Number(amount)
    if (!amount || Number.isNaN(value) || value < minWithdraw) {
      Taro.showToast({ title: `单次提现最低 ${minWithdraw} 元`, icon: 'none' })
      return
    }
    if (value > available) {
      Taro.showToast({ title: '超出可提现余额', icon: 'none' })
      return
    }
    setSubmitting(true)
    try {
      await submitWithdrawal(value)
      Taro.showToast({ title: '提现申请已提交', icon: 'success' })
      setTimeout(() => Taro.navigateBack(), 800)
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '提交失败，请稍后重试', icon: 'none' })
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <View className="page">
      <NavBar title="提现" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="withdraw-card">
            <Text className="mini-t muted">提现金额</Text>
            <View className="amount-row">
              <Text className="cny">¥</Text>
              <Input
                className="amount-input"
                type="digit"
                value={amount}
                placeholder="0.00"
                onInput={e => setAmount(e.detail.value)}
              />
              <Text className="all" onClick={fillAll}>全部提现</Text>
            </View>
            <View className="between">
              <Text className="mini-t muted">可提现 ¥{available.toFixed(2)}</Text>
              <Text className="mini-t muted">单次最低 ¥{minWithdraw.toFixed(2)}</Text>
            </View>
          </View>

          <View className="card method-card">
            <View className="between">
              <View className="row gap10">
                <View className="ic"><Icon name="wechat" tone="green" size={18} /></View>
                <View>
                  <View className="h3">微信零钱</View>
                  <Text className="mini-t muted">实时到账（审核通过后）</Text>
                </View>
              </View>
              <View className="radio-on"><Icon name="check" tone="white" size={11} /></View>
            </View>
          </View>

          <View className="label">提现说明</View>
          <View className="card rule-card">
            <View className="r">
              <Text className="idx">1</Text>
              <Text className="tiny">提现申请提交后进入审核，通常 T+1 个工作日到账；审核期间金额冻结在「提现中」。</Text>
            </View>
            <View className="r">
              <Text className="idx">2</Text>
              <Text className="tiny">仅「已结算」佣金可提现，预估与待确认金额不计入余额。</Text>
            </View>
            <View className="r">
              <Text className="idx">3</Text>
              <Text className="tiny">单笔超过 200 元需完成实名认证与风控校验，必要时需人工复核。</Text>
            </View>
            <View className="r">
              <Text className="idx">4</Text>
              <Text className="tiny">若订单发生退款或售后，对应佣金将追加冲正记录，已提现金额可能从后续佣金中抵扣。</Text>
            </View>
          </View>

          <View className="alert warn mt12">
            <Icon name="shield" tone="orange" size={14} />
            <Text>提现属于资金操作，请确认微信账户为本人所有；平台不会以任何理由索要验证码或支付密码。</Text>
          </View>
        </View>
      </ScrollView>

      <View className="actionbar">
        <View className={`btn primary block ${canSubmit ? '' : 'disabled'}`} onClick={submit}>
          {submitting ? '提交中…' : '确认提现'}
        </View>
      </View>
    </View>
  )
}
