import Taro, { useDidShow } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { babyRecords, currentBaby, getState, refreshState } from '../../services/store'
import { dotDate, monthAge } from '../../utils/date'
import { estimateHeightPercentile, geneticTarget, projectHeight } from '../../utils/percentile'
import type { AppState } from '../../types'
import './height.scss'

const SCENARIOS = [
  { label: '2 岁', months: 24, band: 2.5 },
  { label: '3 岁', months: 36, band: 3 },
  { label: '5 岁', months: 60, band: 3.5 }
]

export default function HeightReference() {
  const [state, setState] = useState<AppState>(getState())
  const [refreshing, setRefreshing] = useState(false)

  useDidShow(() => {
    setState({ ...getState() })
    refreshState().then(next => setState({ ...next }))
  })

  const baby = currentBaby(state)
  const records = babyRecords(baby.id, state)
  const latest = records.slice().reverse().find(item => item.height != null)
  const months = latest ? monthAge(baby.birthday, latest.date) : monthAge(baby.birthday)
  const pct = latest?.height ? estimateHeightPercentile(baby.gender, latest.height, months) : null

  const father = baby.fatherHeight
  const mother = baby.motherHeight
  const hasParents = father != null && mother != null
  const target = hasParents ? geneticTarget(father, mother, baby.gender) : null
  const formula = baby.gender === 'boy' ? '男童公式（父 + 母 + 13）÷ 2' : '女童公式（父 + 母 − 13）÷ 2'

  const scenarios = pct
    ? SCENARIOS.map(item => {
        const value = projectHeight(baby.gender, item.months, pct.z)
        return {
          ...item,
          range: `${(value - item.band).toFixed(0)} – ${(value + item.band).toFixed(0)} cm`
        }
      })
    : []

  const lastDate = latest ? dotDate(latest.date) : '暂无记录'

  const regenerate = async () => {
    setRefreshing(true)
    try {
      const next = await refreshState()
      setState({ ...next })
      Taro.showToast({ title: '参考已更新', icon: 'none' })
    } finally {
      setRefreshing(false)
    }
  }

  return (
    <View className="page">
      <NavBar title="身高参考" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner safe-bottom ref-page">
          <View className="alert warn">
            <Icon name="info" tone="orange" size={15} />
            <Text>以下为基于标准数据与父母身高的粗略参考，不是医学预测，不保证成年身高。</Text>
          </View>

          <View className="label">遗传靶身高参考</View>
          {target != null ? (
            <View className="card target-card">
              <View className="between target-head">
                <View>
                  <Text className="mini-t muted">{formula}</Text>
                  <View className="target-value">
                    <Text className="num">{target.toFixed(1)}</Text>
                    <Text className="tiny muted">cm</Text>
                  </View>
                  <Text className="target-range">
                    参考区间 {(target - 5).toFixed(1)} – {(target + 5).toFixed(1)} cm（±5 cm）
                  </Text>
                </View>
                <Text className="tag gold">群体参考</Text>
              </View>
              <View className="divider" />
              <View className="between parents-line">
                <Text>父亲 {father} cm</Text>
                <Text>母亲 {mother} cm</Text>
                <Text>输入完整度 100%</Text>
              </View>
            </View>
          ) : (
            <View className="card target-empty">
              <View className="row gap8">
                <Icon name="info" tone="muted" size={16} />
                <Text className="h3">还没有父母身高</Text>
              </View>
              <Text className="tiny muted mt6">
                补充父亲与母亲身高后，可计算遗传靶身高参考；未填写时不会伪造结果。
              </Text>
              <View className="btn primary sm mt10" onClick={() => Taro.navigateTo({ url: '/pages/baby/edit' })}>
                去补充父母身高
              </View>
            </View>
          )}

          <View className="label">成长轨迹情景参考</View>
          <View className="card scenario-card">
            {scenarios.length ? (
              <>
                {scenarios.map(item => (
                  <View key={item.label} className="between scenario-row">
                    <Text className="scenario-age">{item.label}</Text>
                    <Text className="scenario-range num">{item.range}</Text>
                  </View>
                ))}
                <View className="between scenario-row adult">
                  <Text className="scenario-age">成年</Text>
                  <Text className="scenario-range num">
                    {target != null
                      ? `${(target - 5).toFixed(0)} – ${(target + 5).toFixed(0)} cm`
                      : '补充父母身高后显示'}
                  </Text>
                </View>
                <View className="std-note">
                  <Icon name="info" tone="muted" size={12} />
                  <Text>
                    按当前 P{pct ? pct.percentile.toFixed(0) : '--'} 沿 WHO 2006 身长/身高曲线延伸，
                    仅展示情景，非临床验证模型。
                  </Text>
                </View>
              </>
            ) : (
              <View className="scenario-empty">
                <Text className="tiny muted">记录一次身高后，可查看 2 / 3 / 5 岁的轨迹情景。</Text>
                <View className="btn ghost sm mt10" onClick={() => Taro.navigateTo({ url: '/pages/growth/record' })}>
                  去记录身高
                </View>
              </View>
            )}
          </View>

          <View className="card basis-card mt12">
            <View className="between">
              <Text className="tiny muted">参考版本</Text>
              <Text className="tiny muted">规则 v1.0 · {lastDate} 生成</Text>
            </View>
            <View className="between mt6">
              <Text className="tiny muted">数据依据</Text>
              <Text className="tiny muted">
                {records.filter(item => item.height != null).length} 条测量 · WHO 2006 · {hasParents ? '父母身高' : '未填父母身高'}
              </Text>
            </View>
          </View>

          <View className="disc mt12">
            遗传靶身高为人群层面的粗略参考。若生长曲线持续偏离或出现喂养困难，请咨询儿科或儿童保健专业人员。
          </View>
        </View>
      </ScrollView>

      <View className="actionbar ref-actions">
        <View className="btn line" onClick={() => Taro.navigateTo({ url: '/pages/baby/edit' })}>
          修改父母身高
        </View>
        <View className={`btn primary ${refreshing ? 'disabled' : ''}`} onClick={regenerate}>
          {refreshing ? '生成中…' : '重新生成参考'}
        </View>
      </View>
    </View>
  )
}
