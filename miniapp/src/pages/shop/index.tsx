import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { PLATFORM, PLATFORM_TABS } from '../../constants/rebate'
import { getState, refreshState } from '../../services/store'
import type { AppState } from '../../types'
import './index.scss'

export default function Shop() {
  const [tab, setTab] = useState<'all' | 'taobao' | 'jd' | 'pdd'>('all')
  const [state, setState] = useState<AppState>(getState())

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const list = state.products.filter(item => (tab === 'all' ? true : item.platform === tab))

  const goRebate = () => Taro.navigateTo({ url: '/pages/rebate/index' })

  return (
    <View className="page">
      <NavBar
        align="left"
        title="好物"
        right={
          <View className="nav-btn" onClick={goRebate}>
            <Icon name="wallet" tone="ink" size={19} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="shop-hero">
            <View className="grow">
              <View className="h3">买对不买贵</View>
              <Text className="mini-t shop-sub">来自三个平台的母婴好物，价格与库存以联盟页面为准</Text>
            </View>
            <View className="shop-badge">
              <Icon name="sparkle" tone="white" size={13} />
              <Text>返利最高 12%</Text>
            </View>
          </View>

          <ScrollView scrollX className="chip-scroll">
            <View className="chip-row">
              {PLATFORM_TABS.map(item => (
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

          <View className="rebate-explain">
            <Icon name="info" tone="green" size={14} />
            <Text className="tiny">
              标价为页面展示价，实际以跳转后的联盟商品页为准；「预估返」在订单确认收货并通过结算周期后才可提现。
            </Text>
          </View>

          <View className="shop-list">
            {list.map(item => {
              const rebate = item.price * item.commissionRate / 100
              return (
                <View
                  key={item.id}
                  className="prod"
                  onClick={() => Taro.navigateTo({ url: `/pages/shop/detail?id=${item.id}` })}
                >
                  <View className={`thumb t${item.tone}`}>
                    <Icon name="bag" tone="green" size={32} />
                  </View>
                  <View className="grow prod-body">
                    <View className="nm">{item.title}</View>
                    <View className="row gap6 mt4">
                      <Text className={PLATFORM[item.platform].className}>{PLATFORM[item.platform].label}</Text>
                      <Text className="mini-t muted">{item.shop}</Text>
                    </View>
                    <View className="tags">
                      {item.tags.map(tag => (
                        <Text key={tag} className="tag grey">{tag}</Text>
                      ))}
                    </View>
                    <View className="price">
                      <Text className="now"><Text>¥</Text>{item.price}</Text>
                      <Text className="was">¥{item.originPrice}</Text>
                      <Text className="rebate">预估返 ¥{rebate.toFixed(2)}</Text>
                    </View>
                    <Text className="mini-t muted sales">{item.sales}</Text>
                  </View>
                </View>
              )
            })}
          </View>

          <View className="disclosure">
            本页商品链接为推广链接，通过链接成交我们可能获得佣金，不影响你的成交价格。
            返利金额与结算规则以返利中心说明为准。
          </View>
        </View>
      </ScrollView>
    </View>
  )
}
