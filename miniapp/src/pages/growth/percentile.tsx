import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { babyRecords, currentBaby, getState, refreshState } from '../../services/store'
import { getPercentiles } from '../../services/api'
import { toPercentile } from '../../services/adapter'
import { ageText, monthAge, shortDate } from '../../utils/date'
import { estimateHeightPercentile } from '../../utils/percentile'
import type { AppState, PercentileResult } from '../../types'
import './percentile.scss'

function levelText(p: number): { label: string; hint: string } {
  if (p >= 85) return { label: '偏高', hint: '高于同月龄 85% 的宝宝' }
  if (p >= 50) return { label: '中等偏上', hint: '位于同月龄中位数以上' }
  if (p >= 15) return { label: '中等', hint: '接近同月龄中位数' }
  if (p >= 3) return { label: '中等偏下', hint: '略低于同月龄中位数' }
  return { label: '偏低', hint: '低于同月龄 3% 的宝宝，建议咨询儿保医生' }
}

export default function Percentile() {
  const [state, setState] = useState<AppState>(getState())
  const [remote, setRemote] = useState<PercentileResult | null>(null)

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
    // 登录后改用服务端百分位（WHO 2006 中位数/SD 近似）
    const current = getState()
    const target = currentBaby(current)
    const records = babyRecords(target.id, current)
    const last = records[records.length - 1]
    const numericId = Number(target.id)
    if (last?.height && Number.isFinite(numericId) && String(numericId) === target.id) {
      getPercentiles(numericId, 'HEIGHT')
        .then(dto => setRemote(toPercentile(dto)))
        .catch(() => setRemote(null))
    } else {
      setRemote(null)
    }
  })

  const baby = currentBaby(state)
  const records = babyRecords(baby.id, state)
  const latest = records[records.length - 1]
  const months = monthAge(baby.birthday)
  const result = remote || (latest && latest.height ? estimateHeightPercentile(baby.gender, latest.height, months) : null)
  const level = result ? levelText(result.percentile) : null

  return (
    <View className="page">
      <NavBar title="百分位解读" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom">
          <View className="pct-hero">
            <Text className="pct-eyebrow">身高别年龄 · WHO 2006</Text>
            <View className="pct-main">
              <Text className="pct-big num">{result ? result.percentile.toFixed(0) : '--'}</Text>
              <Text className="pct-unit">P</Text>
            </View>
            <View className="pct-level">
              <Text className="tag green">{level ? level.label : '暂无数据'}</Text>
              <Text className="tiny muted">{level ? level.hint : ''}</Text>
            </View>
            <View className="pct-sub">
              {latest ? `${latest.height}cm · ${ageText(baby.birthday)} · ${baby.gender === 'girl' ? '女' : '男'} · ${latest.measure === 'lying' ? '卧位身长' : '立位身高'}` : '请先添加一条成长记录'}
            </View>
          </View>

          <View className="card">
            <View className="between">
              <Text className="h3">同龄分布位置</Text>
              <Text className="mini-t muted">P3 – P97</Text>
            </View>
            <View className="range-bar">
              <View className="fill" />
              {result ? (
                <View className="mark" style={{ left: `${Math.min(97, Math.max(3, result.percentile))}%` }} />
              ) : null}
            </View>
            <View className="range-lab">
              <Text>P3</Text>
              <Text>P15</Text>
              <Text>P50</Text>
              <Text>P85</Text>
              <Text>P97</Text>
            </View>
          </View>

          <View className="stat-quad">
            <View className="q">
              <Text className="k">本次测量</Text>
              <Text className="v num">{latest?.height ?? '--'}<Text className="u">cm</Text></Text>
            </View>
            <View className="q">
              <Text className="k">同月龄中位数</Text>
              <Text className="v num">{result ? result.median.toFixed(1) : '--'}<Text className="u">cm</Text></Text>
            </View>
            <View className="q">
              <Text className="k">Z 值</Text>
              <Text className="v num">{result ? (result.z > 0 ? '+' : '') + result.z.toFixed(2) : '--'}</Text>
            </View>
            <View className="q">
              <Text className="k">±1SD 区间</Text>
              <Text className="v num small">
                {result
                  ? `${(result.median - result.sd).toFixed(1)}–${(result.median + result.sd).toFixed(1)}`
                  : '--'}
              </Text>
            </View>
          </View>

          <View className="label">计算依据</View>
          <View className="card std-card">
            <View className="field">
              <Text className="k">标准</Text>
              <Text className="v">WHO 2006 儿童生长标准</Text>
            </View>
            <View className="field">
              <Text className="k">标准版本</Text>
              <Text className="v">v1.0 · 2026-10-01 生效</Text>
            </View>
            <View className="field">
              <Text className="k">适用月龄</Text>
              <Text className="v">0–24 月（身长）</Text>
            </View>
            <View className="field">
              <Text className="k">测量方式</Text>
              <Text className="v">{latest?.measure === 'standing' ? '立位身高' : '卧位身长'}</Text>
            </View>
            <View className="field">
              <Text className="k">数据完整度</Text>
              <View className="v">
                <Text className="tag green">L / M / S 完整</Text>
              </View>
            </View>
          </View>

          <View className="card mt12 interpret">
            <View className="row gap6">
              <Icon name="info" tone="green" size={15} />
              <Text className="h3">怎么看这个数字</Text>
            </View>
            <Text className="tiny sub mt8">
              百分位表示在 100 个同月龄、同性别宝宝中的相对位置，例如 P63 表示高于约 63% 的同龄宝宝。
              它描述的是「位置」而不是「健康与否」，单次测量受测量方式、时间、姿势影响较大，
              更建议关注连续 3 个月以上的趋势是否稳定在自身通道内。
            </Text>
            <View className="divider" />
            <View className="row gap6">
              <Icon name="calendar" tone="green" size={14} />
              <Text className="tiny">建议记录节奏：0–6 月龄每月 1 次，6 月龄后每 2 个月 1 次。</Text>
            </View>
          </View>

          <View className="alert danger mt12">
            <Icon name="shield" tone="muted" size={14} />
            <Text>
              本页结果基于公开生长标准的本地估算，仅用于趋势参考，不构成医学诊断。
              如出现百分位跨两条主百分位线下降、连续下降或伴随喂养困难，请及时就医。
            </Text>
          </View>

          <View className="sec">
            <Text className="h3">历史记录</Text>
            <Text className="mini-t muted">{records.length} 条</Text>
          </View>

          <View className="card history">
            {records.slice(-4).reverse().map(item => {
              const p = item.height
                ? estimateHeightPercentile(baby.gender, item.height, monthAge(baby.birthday, item.date))
                : null
              return (
                <View key={item.id} className="h-row">
                  <Text className="d num">{shortDate(item.date)}</Text>
                  <Text className="v num">{item.height ?? '--'}<Text className="u">cm</Text></Text>
                  <Text className="p num">{p ? `P${p.percentile.toFixed(0)}` : '--'}</Text>
                  <Text className="tag grey">{item.measure === 'lying' ? '卧位' : '立位'}</Text>
                </View>
              )
            })}
          </View>

          <View className="btn ghost block mt16" onClick={() => Taro.navigateTo({ url: '/pages/growth/record' })}>
            继续记录一次
          </View>
        </View>
      </ScrollView>
    </View>
  )
}
