import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import LineChart from '../../components/LineChart'
import { babyRecords, currentBaby, getState, refreshState, updateState } from '../../services/store'
import { PLATFORM } from '../../constants/rebate'
import { monthAge, shortDate } from '../../utils/date'
import { estimateHeightPercentile } from '../../utils/percentile'
import type { AppState } from '../../types'
import './index.scss'

export default function Home() {
  const [state, setState] = useState<AppState>(getState())
  const [recipeIndex, setRecipeIndex] = useState(0)

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const baby = currentBaby(state)
  const records = babyRecords(baby.id, state)
  const latest = records[records.length - 1]
  const months = Math.max(0, Math.floor(monthAge(baby.birthday)))
  const recipeMonths = Math.max(6, months)

  const suggested = state.recipes.filter(r => r.monthMin <= recipeMonths)
  const recipePool = suggested.length ? suggested : state.recipes
  const topRecipe = recipePool.length ? recipePool[recipeIndex % recipePool.length] : undefined
  const products = state.products.slice(0, 3)

  const trend = records.filter(r => r.height).slice(-6)
  const trendValues = trend.map(r => r.height!)
  const pct = latest?.height
    ? estimateHeightPercentile(baby.gender, latest.height, months)
    : null

  const month = latest ? Number(latest.date.slice(5, 7)) : new Date().getMonth() + 1
  const previousMonth = latest
    ? records.filter(r => r.height && r.date.slice(0, 7) < latest.date.slice(0, 7)).slice(-1)[0]
    : undefined
  const monthGrowth = latest?.height != null && previousMonth?.height != null
    ? latest.height - previousMonth.height
    : null
  const reportSub = monthGrowth != null
    ? `身高较上月 ${monthGrowth >= 0 ? '+' : ''}${monthGrowth.toFixed(1)}cm · 查看成长曲线`
    : `本月已记录 ${records.filter(r => r.date.slice(0, 7) === latest?.date.slice(0, 7)).length} 次 · 查看成长曲线`

  const metrics = [
    {
      label: '身高',
      value: latest?.height ?? '--',
      unit: 'cm',
      badge: pct ? `P${pct.percentile.toFixed(0)}` : null
    },
    { label: '体重', value: latest?.weight ?? '--', unit: 'kg', badge: null },
    { label: '头围', value: latest?.head ?? '--', unit: 'cm', badge: null }
  ]

  const switchBaby = () => {
    const items = state.babies.map(b => b.name)
    Taro.showActionSheet({
      itemList: [...items, '添加宝宝'],
      success: res => {
        if (res.tapIndex === items.length) {
          Taro.navigateTo({ url: '/pages/baby/edit' })
          return
        }
        const target = state.babies[res.tapIndex]
        setState({ ...updateState({ currentBabyId: target.id }) })
      }
    })
  }

  const goGrowth = () => Taro.switchTab({ url: '/pages/growth/index' })
  const goShop = () => Taro.switchTab({ url: '/pages/shop/index' })

  return (
    <View className="page">
      <NavBar
        align="left"
        title={state.authed ? `早上好，${state.nickname || '妈妈'}` : '早上好'}
        right={
          <View className="nav-btn" onClick={() => Taro.showToast({ title: '暂无新的提醒', icon: 'none' })}>
            <Icon name="bell" tone="ink" size={19} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          {!state.authed ? (
            <View className="login-tip" onClick={() => Taro.navigateTo({ url: '/pages/login/index' })}>
              <Icon name="info" tone="green" size={16} />
              <Text className="tiny grow">当前为游客浏览，登录后可同步记录与返利</Text>
              <Text className="tiny green">去登录</Text>
            </View>
          ) : null}

          <View className="hero">
            <View className="orb orb-a" />
            <View className="orb orb-b" />

            <View className="hero-top">
              <View className="ava">{baby.name.slice(0, 1)}</View>
              <View className="grow">
                <View className="hero-name">
                  {baby.name}
                  <Text className="pill">{months} 月龄</Text>
                </View>
                <View className="hero-sub">
                  {baby.gender === 'boy' ? '男宝' : '女宝'} · {baby.birthday} 出生 · {latest?.measure === 'standing' ? '立位身高' : '卧位身长'}
                </View>
              </View>
              <View className="switch-baby" onClick={switchBaby}>
                <Text>切换</Text>
                <Icon name="arrow-down" tone="green" size={10} />
              </View>
            </View>

            <View className="hero-metrics">
              {metrics.map(item => (
                <View key={item.label} className="m">
                  <View className="v num">
                    {item.value}
                    <Text className="u">{item.unit}</Text>
                  </View>
                  <View className="k">
                    <Text>{item.label}</Text>
                    {item.badge ? <Text className="green">{item.badge}</Text> : null}
                  </View>
                </View>
              ))}
            </View>

            <View className="mini-chart" onClick={goGrowth}>
              {trendValues.length >= 2 ? (
                <LineChart data={trendValues} height={58} showGrid={false} />
              ) : (
                <View className="mini-empty">
                  <Text className="mini-t muted">记录两次以上生成身高趋势</Text>
                </View>
              )}
              <View className="between chart-foot">
                <Text>身高趋势 · 近 {trendValues.length} 次</Text>
                <Text>{latest ? `${shortDate(latest.date)} 更新` : '暂无记录'}</Text>
              </View>
            </View>
          </View>

          <View className="sec">
            <Text className="h3">今日辅食</Text>
            <View className="more" onClick={() => setRecipeIndex(i => i + 1)}>
              <Text>换一道</Text>
              <Icon name="chev" tone="muted" size={12} />
            </View>
          </View>

          {topRecipe ? (
            <View
              className="recipe"
              onClick={() => Taro.navigateTo({ url: `/pages/food/detail?id=${topRecipe.id}` })}
            >
              <View className={`thumb t${topRecipe.tone}`}>
                <Text className="badge">{topRecipe.monthMin}M+</Text>
                <Icon name="bowl" tone="green" size={30} />
              </View>
              <View className="body">
                <View className="nm">{topRecipe.title}</View>
                <View className="meta">
                  {topRecipe.tags.slice(0, 3).map((tag, index) => (
                    <Text key={tag} className={`tag ${index === 0 ? 'green' : index === 1 ? 'grey' : 'orange'}`}>{tag}</Text>
                  ))}
                </View>
                <View className="foot">
                  <Icon name="clock" tone="muted" size={12} />
                  <Text>{topRecipe.minutes} 分钟 · 1 小碗</Text>
                </View>
              </View>
              <View className="recipe-arrow">
                <Icon name="chev" tone="muted" size={14} />
              </View>
            </View>
          ) : null}

          <View className="sec">
            <Text className="h3">精选好物</Text>
            <View className="more" onClick={goShop}>
              <Text>更多优惠</Text>
              <Icon name="chev" tone="muted" size={12} />
            </View>
          </View>

          <View className="shop-list">
            {products.map(item => {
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
            含推广链接，通过链接购买可能产生佣金；价格与优惠以跳转页面为准
          </View>

          <View className="banner mt12" onClick={goGrowth}>
            <View className="banner-orb bg" />
            <View className="banner-orb bg2" />
            <View className="grow banner-txt">
              <View className="banner-title">{month} 月成长报告已生成</View>
              <View className="banner-sub">{reportSub}</View>
            </View>
            <View className="btn sm banner-btn">查看</View>
          </View>
        </View>
      </ScrollView>
    </View>
  )
}
