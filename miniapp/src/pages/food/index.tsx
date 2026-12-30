import Taro, { useDidShow } from '@tarojs/taro'
import { Input, ScrollView, Text, View } from '@tarojs/components'
import { useMemo, useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { currentBaby, getState, refreshState, toggleRecipeFavorite } from '../../services/store'
import { monthAge } from '../../utils/date'
import type { AppState } from '../../types'
import './index.scss'

const FILTERS = [
  { key: 'all', label: '全部' },
  { key: 'm6', label: '6M+' },
  { key: 'm8', label: '8M+' },
  { key: 'm10', label: '10M+' },
  { key: 'm12', label: '12M+' },
  { key: 'finger', label: '手指食物' },
  { key: 'iron', label: '补铁' }
]

export default function Food() {
  const [filter, setFilter] = useState('all')
  const [keyword, setKeyword] = useState('')
  const [state, setState] = useState<AppState>(getState())

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const baby = currentBaby(state)
  const months = monthAge(baby.birthday)

  const list = useMemo(() => {
    return state.recipes.filter(item => {
      if (keyword && !item.title.includes(keyword)) return false
      if (filter === 'm6') return item.monthMin <= 6
      if (filter === 'm8') return item.monthMin <= 8
      if (filter === 'm10') return item.monthMin <= 10
      if (filter === 'm12') return item.monthMin <= 12
      if (filter === 'finger') return item.tags.includes('手指食物')
      if (filter === 'iron') return item.tags.includes('补铁') || item.tags.includes('高铁')
      return true
    })
  }, [filter, keyword, state.recipes])

  const toggleFav = async (id: string) => {
    try {
      await toggleRecipeFavorite(id)
      setState({ ...getState() })
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '收藏失败', icon: 'none' })
    }
  }

  return (
    <View className="page">
      <NavBar
        align="left"
        title="辅食"
        right={
          <View className="nav-btn" onClick={() => Taro.switchTab({ url: '/pages/mine/index' })}>
            <Icon name="heart" tone="muted" size={19} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="searchbar">
            <Icon name="search" tone="muted" size={16} />
            <Input
              className="search-input"
              value={keyword}
              placeholder="搜食谱 / 食材，如 南瓜、鳕鱼"
              onInput={e => setKeyword(e.detail.value)}
            />
            {keyword ? <Icon name="close" tone="muted" size={14} onClick={() => setKeyword('')} /> : null}
          </View>

          <View className="plan-card">
            <View className="between">
              <View>
                <View className="h3">本周辅食计划</View>
                <View className="mini-t plan-sub">按 {Math.floor(months)} 月龄推荐 · 每天 2 餐辅食</View>
              </View>
              <View className="plan-tag">
                <Icon name="calendar" tone="white" size={13} />
                <Text>3 天</Text>
              </View>
            </View>
            <View className="plan-days">
              {[
                { d: '今天', t: '南瓜小米糊', s: '上午 · 已记录' },
                { d: '明天', t: '西兰花土豆泥', s: '上午 · 待安排' },
                { d: '后天', t: '鳕鱼胡萝卜粥', s: '下午 · 待安排' }
              ].map(item => (
                <View key={item.d} className="day">
                  <Text className="d">{item.d}</Text>
                  <Text className="t">{item.t}</Text>
                  <Text className="s">{item.s}</Text>
                </View>
              ))}
            </View>
            <View className="plan-foot">
              <Icon name="leaf" tone="green" size={13} />
              <Text className="mini-t">新食材一次只加一种，连续观察 3 天</Text>
            </View>
          </View>

          <ScrollView scrollX className="chip-scroll">
            <View className="chip-row">
              {FILTERS.map(item => (
                <View
                  key={item.key}
                  className={`chip ${filter === item.key ? 'on' : ''}`}
                  onClick={() => setFilter(item.key)}
                >
                  {item.label}
                </View>
              ))}
            </View>
          </ScrollView>

          <View className="sec">
            <Text className="h3">{filter === 'all' ? '全部食谱' : FILTERS.find(f => f.key === filter)?.label}</Text>
            <Text className="mini-t muted">{list.length} 个</Text>
          </View>

          {list.length === 0 ? (
            <View className="empty">
              <View className="art"><Icon name="bowl" tone="green" size={34} /></View>
              <View className="h3">没有找到对应食谱</View>
              <Text className="tiny">换个关键词，或看看其他月龄的推荐</Text>
            </View>
          ) : (
            <View className="food-list">
              {list.map(item => (
                <View
                  key={item.id}
                  className="recipe"
                  onClick={() => Taro.navigateTo({ url: `/pages/food/detail?id=${item.id}` })}
                >
                  <View className={`thumb t${item.tone}`}>
                    <Icon name="bowl" tone="green" size={30} />
                    {item.video ? (
                      <View className="video-flag"><Icon name="play" tone="white" size={9} /><Text>视频</Text></View>
                    ) : null}
                  </View>
                  <View className="body">
                    <View className="between">
                      <View className="nm grow">{item.title}</View>
                      <View onClick={() => toggleFav(item.id)} className="fav">
                        <Icon name="heart" tone={state.favorites.includes(item.id) ? 'orange' : 'muted'} size={17} />
                      </View>
                    </View>
                    <View className="meta">
                      <Text className="tag green">{item.monthMin}M+</Text>
                      <Text className="tag grey">{item.minutes} 分钟</Text>
                      {item.tags.map(tag => (
                        <Text key={tag} className="tag orange">{tag}</Text>
                      ))}
                    </View>
                    <View className="foot">
                      <Icon name="info" tone="muted" size={11} />
                      <Text>
                        {item.allergens.length ? `含过敏原：${item.allergens.join('、')}` : '暂无常见过敏原'}
                      </Text>
                    </View>
                  </View>
                </View>
              ))}
            </View>
          )}

          <View className="disc mt12">
            食谱由合作营养师审核，月龄为建议起始月龄；宝宝个体差异、过敏史请以儿保医生意见为准。
            页面不展示任何疾病治疗或功效宣称。
          </View>
        </View>
      </ScrollView>
    </View>
  )
}
