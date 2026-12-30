import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import Sheet from '../../components/Sheet'
import { babyRecords, currentBaby, getState, isLoggedIn, refreshState } from '../../services/store'
import { createMemberOrder, memberPlans, myMembership } from '../../services/api'
import type { MembershipDto, PlanDto } from '../../services/api'
import { formatDateTime } from '../../services/adapter'
import { ageText } from '../../utils/date'
import { withdrawableAmount } from '../../constants/rebate'
import type { AppState } from '../../types'
import './index.scss'

export default function Mine() {
  const [state, setState] = useState<AppState>(getState())
  const [plans, setPlans] = useState<PlanDto[]>([])
  const [membership, setMembership] = useState<MembershipDto | null>(null)
  const [planOpen, setPlanOpen] = useState(false)
  const [selectedPlan, setSelectedPlan] = useState<number | null>(null)
  const [ordering, setOrdering] = useState(false)

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
    if (isLoggedIn()) {
      memberPlans()
        .then(list => {
          setPlans(list)
          setSelectedPlan(current => current ?? list[0]?.id ?? null)
        })
        .catch(() => setPlans([]))
      myMembership()
        .then(info => setMembership(info))
        .catch(() => setMembership(null))
    }
  })

  const openPlans = () => {
    if (!isLoggedIn()) {
      Taro.navigateTo({ url: '/pages/login/index' })
      return
    }
    setPlanOpen(true)
  }

  const subscribe = async () => {
    if (selectedPlan == null || ordering) return
    setOrdering(true)
    try {
      const order = await createMemberOrder(selectedPlan)
      setPlanOpen(false)
      Taro.showModal({
        title: '订单已创建',
        content: `订单号 ${order.orderNo}\n金额 ¥${Number(order.amount).toFixed(2)}\n微信支付接入后可完成付款并自动开通权益。`,
        showCancel: false,
        confirmText: '我知道了'
      })
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '开通失败，请稍后重试', icon: 'none' })
    } finally {
      setOrdering(false)
    }
  }

  const baby = currentBaby(state)
  const records = babyRecords(baby.id, state)
  const settled = state.wallet
    ? state.wallet.settled
    : state.rebates.filter(r => r.status === 'SETTLED').reduce((sum, r) => sum + r.commission, 0)
  const pending = state.wallet
    ? state.wallet.pending
    : state.rebates
        .filter(r => r.status === 'PENDING' || r.status === 'CONFIRMED')
        .reduce((sum, r) => sum + r.commission, 0)
  const withdrawing = state.wallet ? state.wallet.withdrawing : state.withdrawing
  const available = state.wallet ? state.wallet.withdrawable : withdrawableAmount(settled, state.withdrawing)

  const showPrivacy = () => {
    Taro.showModal({
      title: '隐私与数据',
      content: '宝宝档案与成长记录仅用于曲线与内容推荐，不用于广告定向。你可以随时导出或删除数据；协作者权限按宝宝最小化授予并可撤销。',
      confirmText: '我知道了',
      showCancel: false
    })
  }

  const showCollab = () => {
    Taro.showModal({
      title: '家庭协作者',
      content: 'V1.0 支持邀请家人共同记录：对方仅能查看被授权宝宝的记录，权限可随时撤销。该页面将在下一迭代随账号体系一起上线。',
      confirmText: '好的',
      showCancel: false
    })
  }

  const showAbout = () => {
    Taro.showModal({
      title: '关于芽芽成长',
      content: '芽芽成长 V1.0（演示版）\n成长记录 · 辅食参考 · 母婴好物返利\n数据标准：WHO 2006 / v1.0',
      confirmText: '关闭',
      showCancel: false
    })
  }

  return (
    <View className="page">
      <NavBar
        align="left"
        title="我的"
        right={
          <View className="nav-btn" onClick={showPrivacy}>
            <Icon name="gear" tone="muted" size={19} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="profile">
            <View className="ava lg">{state.nickname.slice(0, 1)}</View>
            <View className="grow">
              <View className="row gap6">
                <Text className="h2">{state.nickname}</Text>
                <Text className="tag grey">免费版</Text>
              </View>
              <Text className="mini-t muted mt2">
                {state.authed ? `已登录 · ${state.babies.length} 个宝宝档案` : '游客模式 · 登录后同步数据'}
              </Text>
            </View>
            {!state.authed ? (
              <View className="btn xs primary" onClick={() => Taro.navigateTo({ url: '/pages/login/index' })}>
                登录
              </View>
            ) : null}
          </View>

          <View className="baby-strip" onClick={() => Taro.navigateTo({ url: '/pages/baby/edit' })}>
            <View className="ava sm">{baby.name.slice(0, 1)}</View>
            <View className="grow">
              <View className="row gap6">
                <Text className="h3">{baby.name}</Text>
                <Text className="tag green">{ageText(baby.birthday)}</Text>
              </View>
              <Text className="mini-t muted">{records.length} 条成长记录 · 最近 {records.length ? records[records.length - 1].date : '暂无'}</Text>
            </View>
            <Icon name="chev" tone="muted" size={15} />
          </View>

          <View className="balance">
            <View className="glow" />
            <View className="between">
              <Text className="k">可提现（已结算 - 提现中）</Text>
              <View className="balance-help" onClick={() => Taro.navigateTo({ url: '/pages/rebate/index' })}>
                <Text>明细</Text>
                <Icon name="chev" tone="white" size={11} />
              </View>
            </View>
            <View className="v"><Text>¥</Text>{available.toFixed(2)}</View>
            <View className="balance-foot">
              <View className="bf">
                <Text className="bf-v num">¥{pending.toFixed(2)}</Text>
                <Text className="bf-k">待确认</Text>
              </View>
              <View className="bf">
                <Text className="bf-v num">¥{withdrawing.toFixed(2)}</Text>
                <Text className="bf-k">提现中</Text>
              </View>
              <View className="btn xs balance-btn" onClick={() => Taro.navigateTo({ url: '/pages/rebate/withdraw' })}>
                提现
              </View>
            </View>
          </View>

          <View className="member-card">
            <View className="grow">
              <View className="row gap6">
                <Icon name="sparkle" tone="gold" size={15} />
                <Text className="h3">芽芽会员</Text>
                <Text className="tag gold">{membership?.active ? '已开通' : 'V1.1'}</Text>
              </View>
              <Text className="mini-t member-sub">
                {membership?.active
                  ? `权益至 ${formatDateTime(membership.expiresAt)}，续费可叠加时长`
                  : '进阶曲线解读、食谱计划与专属客服；不含任何医疗诊断承诺'}
              </Text>
            </View>
            <View className="btn xs line" onClick={openPlans}>
              {membership?.active ? '续费' : '了解'}
            </View>
          </View>

          <View className="sec">
            <Text className="h3">我的服务</Text>
          </View>
          <View className="card cell-card">
            <View className="cell" onClick={() => Taro.navigateTo({ url: '/pages/baby/edit' })}>
              <View className="ic"><Icon name="user" tone="green" size={17} /></View>
              <View className="grow">
                <View className="t">宝宝档案</View>
                <View className="s">出生信息、性别与关系</View>
              </View>
              <View className="end"><Icon name="chev" tone="muted" size={14} /></View>
            </View>
            <View className="cell" onClick={() => Taro.navigateTo({ url: '/pages/rebate/index' })}>
              <View className="ic warm"><Icon name="wallet" tone="orange" size={17} /></View>
              <View className="grow">
                <View className="t">返利中心</View>
                <View className="s">订单、结算与提现记录</View>
              </View>
              <View className="end"><Text className="mini-t">¥{available.toFixed(2)}</Text><Icon name="chev" tone="muted" size={14} /></View>
            </View>
            <View className="cell" onClick={showCollab}>
              <View className="ic blue"><Icon name="user" tone="muted" size={17} /></View>
              <View className="grow">
                <View className="t">家庭协作者</View>
                <View className="s">邀请家人共同记录，可撤销权限</View>
              </View>
              <View className="end"><Text className="tag grey">下一迭代</Text><Icon name="chev" tone="muted" size={14} /></View>
            </View>
            <View
              className="cell"
              onClick={() => Taro.showToast({ title: '收藏内容在辅食页可见', icon: 'none' })}
            >
              <View className="ic grey"><Icon name="heart" tone="muted" size={17} /></View>
              <View className="grow">
                <View className="t">我的收藏</View>
                <View className="s">{state.favorites.length} 个食谱</View>
              </View>
              <View className="end"><Icon name="chev" tone="muted" size={14} /></View>
            </View>
          </View>

          <View className="sec">
            <Text className="h3">设置与支持</Text>
          </View>
          <View className="card cell-card">
            <View className="cell" onClick={showPrivacy}>
              <View className="ic"><Icon name="shield" tone="green" size={17} /></View>
              <View className="grow">
                <View className="t">隐私与数据</View>
                <View className="s">导出、删除与授权管理</View>
              </View>
              <View className="end"><Icon name="chev" tone="muted" size={14} /></View>
            </View>
            <View className="cell" onClick={showAbout}>
              <View className="ic grey"><Icon name="info" tone="muted" size={17} /></View>
              <View className="grow">
                <View className="t">关于芽芽成长</View>
                <View className="s">版本 V1.0 · 标准版本 v1.0</View>
              </View>
              <View className="end"><Icon name="chev" tone="muted" size={14} /></View>
            </View>
          </View>

          <View className="disclosure">
            成长与喂养内容仅供参考，不构成医疗诊断或治疗建议；如有健康问题请咨询专业医生。
          </View>
        </View>
      </ScrollView>

      <Sheet
        open={planOpen}
        title="选择会员套餐"
        onClose={() => setPlanOpen(false)}
        footer={
          <View className={`btn primary block ${ordering ? 'disabled' : ''}`} onClick={subscribe}>
            {ordering ? '创建订单中…' : '立即开通'}
          </View>
        }
      >
        {plans.length === 0 ? (
          <Text className="tiny muted">套餐加载中，请稍后重试</Text>
        ) : (
          plans.map(plan => {
            const active = selectedPlan === plan.id
            return (
              <View
                key={plan.id}
                className="card sm"
                style={{
                  marginBottom: Taro.pxTransform(10),
                  border: active ? '1px solid #5E8C33' : '1px solid transparent'
                }}
                onClick={() => setSelectedPlan(plan.id)}
              >
                <View className="between">
                  <View className="grow">
                    <View className="row gap6">
                      <Text className="h3">{plan.name}</Text>
                      <Text className="tag gold">{plan.periodMonths} 个月</Text>
                    </View>
                    <View className="tags mt6">
                      {plan.benefits.map(benefit => (
                        <Text key={benefit} className="tag grey">{benefit}</Text>
                      ))}
                    </View>
                  </View>
                  <Text className="num ml10" style={{ fontSize: Taro.pxTransform(20), color: '#B4791F' }}>
                    ¥{Number(plan.price).toFixed(2)}
                  </Text>
                </View>
              </View>
            )
          })
        )}
        <View className="disc mt10">
          支付能力接入微信支付后开启；当前创建待支付订单用于联调，不会扣款。
        </View>
      </Sheet>
    </View>
  )
}
