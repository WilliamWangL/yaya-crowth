import Taro from '@tarojs/taro'
import { Input, Picker, ScrollView, Text, View } from '@tarojs/components'
import { useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { currentBaby, getState, saveBabyProfile } from '../../services/store'
import { dotDate, today } from '../../utils/date'
import type { Gender } from '../../types'
import './edit.scss'

export default function BabyEdit() {
  const baby = currentBaby(getState())
  const [name, setName] = useState(baby.name)
  const [gender, setGender] = useState<Gender>(baby.gender)
  const [birthday, setBirthday] = useState(baby.birthday)
  const [birthHeight, setBirthHeight] = useState(baby.birthHeight ? String(baby.birthHeight) : '')
  const [birthWeight, setBirthWeight] = useState(baby.birthWeight ? String(baby.birthWeight) : '')
  const [fatherHeight, setFatherHeight] = useState(baby.fatherHeight ? String(baby.fatherHeight) : '')
  const [motherHeight, setMotherHeight] = useState(baby.motherHeight ? String(baby.motherHeight) : '')
  const [relation, setRelation] = useState(baby.relation)

  const save = async () => {
    if (!name.trim()) {
      Taro.showToast({ title: '请填写宝宝小名', icon: 'none' })
      return
    }
    if (birthday > today()) {
      Taro.showToast({ title: '生日不能晚于今天', icon: 'none' })
      return
    }
    for (const [label, value] of [['父亲身高', fatherHeight], ['母亲身高', motherHeight]] as const) {
      if (!value) continue
      const height = Number(value)
      if (!Number.isFinite(height) || height < 120 || height > 220) {
        Taro.showToast({ title: `${label}应在 120-220cm`, icon: 'none' })
        return
      }
    }
    try {
      Taro.showLoading({ title: '保存中' })
      await saveBabyProfile({
        name: name.trim(),
        gender,
        birthday,
        birthHeight: birthHeight ? Number(birthHeight) : undefined,
        birthWeight: birthWeight ? Number(birthWeight) : undefined,
        fatherHeight: fatherHeight ? Number(fatherHeight) : null,
        motherHeight: motherHeight ? Number(motherHeight) : null,
        relation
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
      <NavBar title="宝宝档案" back />

      <ScrollView scrollY className="page-scroll">
        <View className="scroll-inner">
          <View className="avatar-block">
            <View className={`ava xl ${gender === 'boy' ? 'orange' : ''}`}>{name.slice(0, 1) || '宝'}</View>
            <Text className="mini-t muted mt8">头像使用小名首字，正式版本可上传照片</Text>
          </View>

          <View className="card form-card">
            <View className="field">
              <Text className="k">宝宝小名<Text className="req">*</Text></Text>
              <View className="v">
                <Input
                  className="input name-input"
                  value={name}
                  maxlength={10}
                  placeholder="如 小满"
                  onInput={e => setName(e.detail.value)}
                />
              </View>
            </View>

            <View className="field">
              <Text className="k">性别</Text>
              <View className="v">
                <View className="seg gender">
                  <View className={`s ${gender === 'girl' ? 'on' : ''}`} onClick={() => setGender('girl')}>女宝</View>
                  <View className={`s ${gender === 'boy' ? 'on' : ''}`} onClick={() => setGender('boy')}>男宝</View>
                </View>
              </View>
            </View>

            <Picker mode="date" value={birthday} end={today()} onChange={e => setBirthday(e.detail.value)}>
              <View className="field">
                <Text className="k">出生日期<Text className="req">*</Text></Text>
                <View className="v">
                  <Text className="num">{dotDate(birthday)}</Text>
                  <Icon name="calendar" tone="muted" size={15} />
                </View>
              </View>
            </Picker>

            <View className="field">
              <Text className="k">出生身长</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={birthHeight}
                  placeholder="选填"
                  onInput={e => setBirthHeight(e.detail.value)}
                />
                <Text className="unit">cm</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">出生体重</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={birthWeight}
                  placeholder="选填"
                  onInput={e => setBirthWeight(e.detail.value)}
                />
                <Text className="unit">kg</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">父亲身高</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={fatherHeight}
                  placeholder="选填"
                  onInput={e => setFatherHeight(e.detail.value)}
                />
                <Text className="unit">cm</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">母亲身高</Text>
              <View className="v">
                <Input
                  className="input"
                  type="digit"
                  value={motherHeight}
                  placeholder="选填"
                  onInput={e => setMotherHeight(e.detail.value)}
                />
                <Text className="unit">cm</Text>
              </View>
            </View>

            <View className="field">
              <Text className="k">我是宝宝的</Text>
              <View className="v">
                <View className="seg relation">
                  {['妈妈', '爸爸', '其他'].map(item => (
                    <View
                      key={item}
                      className={`s ${relation === item ? 'on' : ''}`}
                      onClick={() => setRelation(item)}
                    >
                      {item}
                    </View>
                  ))}
                </View>
              </View>
            </View>
          </View>

          <View className="helper">父母身高仅用于遗传靶身高参考，可随时修改或清空。</View>

          <View className="alert info mt12">
            <Icon name="shield" tone="green" size={14} />
            <Text>
              宝宝信息属于儿童个人信息，仅用于生长曲线、月龄内容推荐；创建前需监护人同意，可随时导出或删除。
            </Text>
          </View>

          <View className="disc mt12">
            性别与出生日期决定使用的生长标准（男童 / 女童），修改后历史记录的百分位会按新标准重新计算。
          </View>
        </View>
      </ScrollView>

      <View className="actionbar">
        <View className="btn primary block" onClick={save}>保存档案</View>
      </View>
    </View>
  )
}
