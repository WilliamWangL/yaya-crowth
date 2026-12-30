import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useMemo, useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import StatusPill from '../../components/StatusPill'
import { PLATFORM, REBATE_STATUS, withdrawableAmount } from '../../constants/rebate'
import { getState, refreshState } from '../../services/store'
import type { AppState, RebateStatus } from '../../types'
import './index.scss'

type TabKey = 'all' | 'pending' | 'settled' | 'estimated' | 'invalid'

const TABS: { key: TabKey; label: string }[] = [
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

export default function Rebate() {
  const [state, setState] = useState<AppState>(getState())
  const [tab, setTab] = useState<TabKey>('all')

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const settled = state.wallet
    ? state.wallet.settled
    : state.rebates.filter(r => r.status === 'SETTLED').reduce((s, r) => s + r.commission, 0)
  const pending = state.wallet
    ? state.wallet.pending
    : state.rebates
        .filter(r => r.status === 'PENDING' || r.status === 'CONFIRMED')
        .reduce((s, r) => s + r.commission, 0)
  const withdrawing = state.wallet ? state.wallet.withdrawing : state.withdrawing
  const available = state.wallet ? state.wallet.withdrawable : withdrawableAmount(settled, state.withdrawing)

  const list = useMemo(() => {
    const statuses = TAB_STATUS[tab]
    return state.rebates
      .filter(r => (statuses.length ? statuses.includes(r.status) : true))
      .slice()
      .sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
  }, [tab, state.rebates])

  return (
    <View className="page">
      <NavBar title="返利中心" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="balance">
            <View className="glow" />
            <Text className="k">可提现余额</Text>
            <View className="v"><Text>¥</Text>{available.toFixed(2)}</View>
            <View className="balance-row">
              <View className="bf">
                <Text className="bf-v num">¥{pending.toFixed(2)}</Text>
                <Text className="bf-k">待确认</Text>
              </View>
              <View className="bf">
                <Text className="bf-v num">¥{withdrawing.toFixed(2)}</Text>
                <Text className="bf-k">提现中</Text>
              </View>
              <View className="bf">
                <Text className="bf-v num">¥{settled.toFixed(2)}</Text>
                <Text className="bf-k">累计已结算</Text>
              </View>
              <View
                className="btn xs withdraw-btn"
                onClick={() => Taro.navigateTo({ url: '/pages/rebate/withdraw' })}
              >
                提现
              </View>
            </View>
            <Text className="mini-t balance-note">
              可提现 = 已结算 − 提现中；预估与待确认金额不可提现
            </Text>
          </View>

          <ScrollView scrollX className="chip-scroll">
            <View className="chip-row">
              {TABS.map(item => (
                <View
                  key={item.key}
                  className={`chip ${tab === item.key ? 'on' : ''}`}
                  onClick={() => setTab(item.key)}
                >
                  {item.label}
                </View>
              ))}
            </View>
          </ScrollView>

          <View className="rebate-list">
            {list.map(item => (
              <View key={item.id} className="card sm rebate-item">
                <View className="between">
                  <View className="row gap6">
                    <Text className={PLATFORM[item.platform].className}>{PLATFORM[item.platform].label}</Text>
                    <Text className="mini-t muted">{item.createdAt}</Text>
                  </View>
                  <StatusPill status={item.status} />
                </View>

                <Text className="title clamp2">{item.title}</Text>

                <View className="between mt8">
                  <View className="col">
                    <Text className="mini-t muted">订单金额 ¥{item.amount.toFixed(2)}</Text>
                    {item.orderNo ? <Text className="mini-t muted">订单号 {item.orderNo}</Text> : null}
                  </View>
                  <View className="amount-col">
                    <Text className="amount num">¥{item.commission.toFixed(2)}</Text>
                    <Text className="mini-t muted">{item.status === 'ESTIMATED' ? '预估' : '佣金'}</Text>
                  </View>
                </View>

                {item.note ? (
                  <View className="note-line">
                    <Icon name="info" tone="muted" size={11} />
                    <Text className="mini-t muted">{item.note}</Text>
                  </View>
                ) : null}
              </View>
            ))}

            {list.length === 0 ? (
              <View className="empty">
                <View className="art"><Icon name="wallet" tone="green" size={32} /></View>
                <View className="h3">该分类下暂无记录</View>
                <Text className="tiny">从「好物」页跳转购买后，订单会在这里同步</Text>
              </View>
            ) : null}
          </View>

          <View className="sec">
            <Text className="h3">状态说明</Text>
          </View>
          <View className="card rule-card">
            {(Object.keys(REBATE_STATUS) as RebateStatus[]).map(key => (
              <View key={key} className="rule-row">
                <StatusPill status={key} />
                <Text className="mini-t muted grow">{REBATE_STATUS[key].hint}</Text>
              </View>
            ))}
          </View>

          <View className="disc mt12">
            返利为联盟佣金的用户分成，金额随平台政策、优惠与退货变化；
            钱包流水只追加不修改，售后冲正会新增一条反向记录。提现需完成实名与风控校验。
          </View>
        </View>
      </ScrollView>
    </View>
  )
}
