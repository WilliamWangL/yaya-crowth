import Taro from '@tarojs/taro'
import { Input, Picker, ScrollView, Text, Textarea, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { currentBaby, getState, saveGrowthRecord } from '../../services/store'
import { dotDate, today } from '../../utils/date'
import './index.scss'

export default function Record() {
  const baby = currentBaby(getState())
  const [date, setDate] = useState(today())
  const [height, setHeight] = useState('')
  const [weight, setWeight] = useState('')
  const [head, setHead] = useState('')
  const [measure, setMeasure] = useState<'lying' | 'standing'>('lying')
  const [note, setNote] = useState('')
  const [photo, setPhoto] = useState('')

  const pickPhoto = () => {
    Taro.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sizeType: ['compressed'],
      success: res => {
        setPhoto(res.tempFiles[0].tempFilePath)
      }
    })
  }

  const save = async () => {
    const h = Number(height)
    if (!height || Number.isNaN(h) || h < 20 || h > 120) {
      Taro.showToast({ title: '请填写有效身高（20–120cm）', icon: 'none' })
      return
    }
    if (Number(weight) && (Number(weight) < 1 || Number(weight) > 40)) {
      Taro.showToast({ title: '请检查体重范围', icon: 'none' })
      return
    }
    try {
      Taro.showLoading({ title: '保存中' })
      await saveGrowthRecord(baby.id, {
        date,
        height: h,
        weight: weight ? Number(weight) : undefined,
        head: head ? Number(head) : undefined,
        measure,
        note: note || undefined
      })
      Taro.hideLoading()
      Taro.showToast({ title: '已保存', icon: 'success' })
      setTimeout(() => Taro.navigateBack(), 500)
    } catch (e) {
      Taro.hideLoading()
      Taro.showToast({ title: (e as Error).message || '保存失败', icon: 'none' })
    }
  }

  return (
    <View className="page">
      <NavBar title="记录身高体重" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner">
          <View className="card form-card">
            <Picker mode="date" value={date} end={today()} onChange={e => setDate(e.detail.value)}>
              <View className="field">
                <Text className="k">测量日期</Text>
                <View className="v">
                  <Text className="num">{dotDate(date)}</Text>
                  <Icon name="calendar" tone="muted" size={15} />
                </View>
              </View>
            </Picker>

            <View className="field">
              <Text className="k">身长 / 身高<Text className="req">*</Text></Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={height}
                  placeholder="0.0"
                  onInput={e => setHeight(e.detail.value)}
                />
                <Text className="unit">cm</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">体重</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={weight}
                  placeholder="0.00"
                  onInput={e => setWeight(e.detail.value)}
                />
                <Text className="unit">kg</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">头围</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={head}
                  placeholder="选填"
                  onInput={e => setHead(e.detail.value)}
                />
                <Text className="unit">cm</Text>
              </View>
            </View>
          </View>

          <View className="label">测量方式</View>
          <View className="card form-card">
            <View className="seg">
              <View className={`s ${measure === 'lying' ? 'on' : ''}`} onClick={() => setMeasure('lying')}>卧位身长</View>
              <View className={`s ${measure === 'standing' ? 'on' : ''}`} onClick={() => setMeasure('standing')}>立位身高</View>
            </View>
            <View className="helper">2 岁前建议卧位测量；生产环境将按宝宝月龄自动推荐并写入标准版本。</View>
          </View>

          <View className="label">备注</View>
          <View className="card form-card">
            <Textarea
              className="textarea"
              value={note}
              placeholder="例如：社区体检、餐前测量、最近感冒"
              maxlength={120}
              onInput={e => setNote(e.detail.value)}
            />
            <View className="uploader" onClick={pickPhoto}>
              {photo ? (
                <View className="photo" style={{ backgroundImage: `url(${photo})` }} />
              ) : (
                <>
                  <Icon name="camera" tone="muted" size={20} />
                  <Text className="mini-t muted">体检单</Text>
                </>
              )}
            </View>
          </View>

          <View className="alert warn mt12">
            <Icon name="info" tone="orange" size={14} />
            <Text>
              测量方式会影响标准比对：卧位身长通常比立位身高多 0.7cm 左右。请尽量保持同一时间、同一方式测量。
            </Text>
          </View>

          <View className="disc mt12">
            记录仅用于生成成长曲线与内容推荐，不会公开展示；协作者记录会标注来源，可在家庭成员页随时撤销权限。
          </View>
        </View>
      </ScrollView>

      <View className="actionbar">
        <View className="btn primary block" onClick={save}>保存记录</View>
      </View>
    </View>
  )
}
