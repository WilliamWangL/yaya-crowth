import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import LineChart from '../../components/LineChart'
import { babyRecords, currentBaby, getState, refreshState } from '../../services/store'
import { ageText, dotDate, monthAge, shortDate } from '../../utils/date'
import { estimateHeightPercentile } from '../../utils/percentile'
import type { AppState } from '../../types'
import './index.scss'

type Metric = 'height' | 'weight' | 'head'

const METRIC_LABEL: Record<Metric, string> = {
  height: '身高',
  weight: '体重',
  head: '头围'
}

const METRIC_UNIT: Record<Metric, string> = {
  height: 'cm',
  weight: 'kg',
  head: 'cm'
}

export default function Growth() {
  const [state, setState] = useState<AppState>(getState())
  const [metric, setMetric] = useState<Metric>('height')

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const baby = currentBaby(state)
  const records = babyRecords(baby.id, state).slice().reverse()
  const latest = records[0]
  const months = monthAge(baby.birthday)
  const pct = latest && latest.height
    ? estimateHeightPercentile(baby.gender, latest.height, months)
    : null

  const series = records
    .filter(r => (metric === 'head' ? !!r.head : metric === 'height' ? !!r.height : !!r.weight))
    .slice(0, 6)
    .reverse()

  const values = series.map(r => (metric === 'height' ? r.height! : metric === 'weight' ? r.weight! : r.head!))
  const labels = series.map(r => shortDate(r.date))
  const latestValue = latest ? (metric === 'height' ? latest.height : metric === 'weight' ? latest.weight : latest.head) : undefined

  return (
    <View className="page">
      <NavBar
        title="成长"
        right={
          <View className="nav-btn" onClick={() => Taro.navigateTo({ url: '/pages/growth/record' })}>
            <Icon name="plus" tone="green" size={21} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="baby-line">
            <View className="ava sm">{baby.name.slice(0, 1)}</View>
            <View className="grow">
              <View className="row gap6">
                <Text className="h3">{baby.name}</Text>
                <Text className="tag green">{ageText(baby.birthday)}</Text>
              </View>
              <Text className="mini-t muted">最近记录 {latest ? dotDate(latest.date) : '暂无'}</Text>
            </View>
            <View
              className="btn xs line"
              onClick={() => Taro.navigateTo({ url: '/pages/baby/edit' })}
            >
              宝宝档案
            </View>
          </View>

          <View className="card chart-card">
            <View className="between">
              <View className="seg mini grow">
                {(Object.keys(METRIC_LABEL) as Metric[]).map(key => (
                  <View
                    key={key}
                    className={`s ${metric === key ? 'on' : ''}`}
                    onClick={() => setMetric(key)}
                  >
                    {METRIC_LABEL[key]}
                  </View>
                ))}
              </View>
            </View>

            <View className="chart-value">
              <Text className="v num">{latestValue ?? '--'}</Text>
              <Text className="unit">{METRIC_UNIT[metric]}</Text>
              {pct && metric === 'height' ? (
                <View
                  className="pct-badge"
                  onClick={() => Taro.navigateTo({ url: '/pages/growth/percentile' })}
                >
                  <Text>P{pct.percentile.toFixed(0)}</Text>
                  <Icon name="chev" tone="green" size={12} />
                </View>
              ) : null}
            </View>

            {values.length >= 2 ? (
              <LineChart data={values} labels={labels} height={130} />
            ) : (
              <View className="empty-chart">
                <Text className="tiny muted">记录两次以上可生成曲线</Text>
              </View>
            )}

            <View className="std-note">
              <Icon name="info" tone="muted" size={12} />
              <Text>标准：WHO 2006 生长标准 · 版本 v1.0 · 卧位测量；结果仅作参考，不构成医学诊断。</Text>
            </View>
          </View>

          <View
            className="pct-card"
            onClick={() => Taro.navigateTo({ url: '/pages/growth/percentile' })}
          >
            <View className="grow">
              <View className="row gap6">
                <Icon name="trophy" tone="gold" size={16} />
                <Text className="h3">百分位解读</Text>
              </View>
              <Text className="tiny muted mt4">同龄同性别宝宝的相对位置，单次测量只做趋势参考</Text>
            </View>
            <View className="pct-num">
              <Text className="big num">{pct ? pct.percentile.toFixed(0) : '--'}</Text>
              <Text className="small">P</Text>
            </View>
            <Icon name="chev" tone="muted" size={14} />
          </View>

          <View
            className="card sm ref-entry"
            onClick={() => Taro.navigateTo({ url: '/pages/growth/height' })}
          >
            <View className="ic"><Icon name="trophy" tone="gold" size={17} /></View>
            <View className="grow">
              <Text className="h3 ref-entry-title">身高参考</Text>
              <Text className="mini-t muted">遗传靶身高 · 成长轨迹情景</Text>
            </View>
            <Icon name="chev" tone="muted" size={14} />
          </View>

          <View className="sec">
            <Text className="h3">全部记录</Text>
            <Text className="mini-t muted">{records.length} 条</Text>
          </View>

          <View className="card record-list">
            {records.map(item => (
              <View key={item.id} className="record-row">
                <View className="date-col">
                  <Text className="d">{shortDate(item.date)}</Text>
                  <Text className="y">{item.date.slice(0, 4)}</Text>
                </View>
                <View className="line-col">
                  <View className="dot" />
                  <View className="line" />
                </View>
                <View className="grow">
                  <View className="row gap8">
                    {item.height ? <Text className="val">{item.height}<Text className="u">cm</Text></Text> : null}
                    {item.weight ? <Text className="val">{item.weight}<Text className="u">kg</Text></Text> : null}
                    {item.head ? <Text className="val soft">{item.head}<Text className="u">cm</Text></Text> : null}
                  </View>
                  <View className="row gap6 mt4">
                    <Text className="tag grey">{item.measure === 'lying' ? '卧位' : '立位'}</Text>
                    <Text className="mini-t muted">{item.source === 'clinic' ? '体检' : item.source === 'collab' ? '协作者记录' : '自己记录'} · {item.recorder}</Text>
                  </View>
                  {item.note ? <Text className="note">{item.note}</Text> : null}
                </View>
              </View>
            ))}
          </View>

          <View className="disc mt12">
            身长 / 身高在 2 岁前建议卧位测量，2 岁后立位测量；切换方式会产生约 0.7cm 的系统差异，解读曲线时需保持一致。
          </View>
        </View>
      </ScrollView>

      <View className="fab" onClick={() => Taro.navigateTo({ url: '/pages/growth/record' })}>
        <Icon name="plus" tone="white" size={24} />
      </View>
    </View>
  )
}
