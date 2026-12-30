import Taro from '@tarojs/taro'
import { Text, View } from '@tarojs/components'
import { useState } from 'react'
import Icon from '../../components/Icon'
import { login } from '../../services/store'
import './index.scss'

export default function Login() {
  const [agreed, setAgreed] = useState(false)
  const [loading, setLoading] = useState(false)

  const handleLogin = async () => {
    if (!agreed) {
      Taro.showToast({ title: '请先阅读并同意协议', icon: 'none' })
      return
    }
    if (loading) return
    setLoading(true)
    try {
      // 小程序 wx.login 取 code，后端换 JWT；演示模式由服务端回落 demo 账号
      await login()
      Taro.showToast({ title: '登录成功', icon: 'success' })
      setTimeout(() => Taro.switchTab({ url: '/pages/index/index' }), 500)
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '登录失败，请稍后重试', icon: 'none' })
    } finally {
      setLoading(false)
    }
  }

  const handleGuest = () => {
    Taro.switchTab({ url: '/pages/index/index' })
  }

  const openDoc = (type: 'user' | 'privacy' | 'child') => {
    const titleMap = {
      user: '用户协议',
      privacy: '隐私政策',
      child: '儿童个人信息保护规则'
    }
    Taro.showModal({
      title: titleMap[type],
      content: 'V1.0 演示版本，正式协议文本将在上线前由法务确认并接入富文本页面。',
      showCancel: false,
      confirmText: '我知道了'
    })
  }

  return (
    <View className="login">
      <View className="login-brand">
        <View className="logo-lg">芽</View>
        <View className="ln">芽芽成长</View>
        <View className="ls">记录每一天，陪他慢慢长大</View>
      </View>

      <View className="login-art">
        <View className="art-ring" />
        <View className="art-core">
          <Text className="art-char">芽</Text>
        </View>
        <View className="art-chip c1">
          <Icon name="growth" tone="green" size={14} />
          <Text>身高曲线</Text>
        </View>
        <View className="art-chip c2">
          <Icon name="bowl" tone="orange" size={14} />
          <Text>今日辅食</Text>
        </View>
        <View className="art-chip c3">
          <Icon name="shield" tone="green" size={14} />
          <Text>隐私保护</Text>
        </View>
      </View>

      <View className="login-cta">
        <View className={`btn primary block ${loading ? 'disabled' : ''}`} onClick={handleLogin}>
          <Icon name="wechat" tone="white" size={19} />
          {loading ? '登录中…' : '微信一键登录'}
        </View>
        <View className="btn plain block" onClick={handleGuest}>先随便看看</View>
        <View className="agree">
          <View className={`check ${agreed ? 'on' : ''}`} onClick={() => setAgreed(v => !v)}>
            {agreed ? <Icon name="check" tone="white" size={11} /> : null}
          </View>
          <Text className="tiny">
            我已阅读并同意
            <Text className="link" onClick={() => openDoc('user')}>《用户协议》</Text>
            <Text className="link" onClick={() => openDoc('privacy')}>《隐私政策》</Text>
            <Text className="link" onClick={() => openDoc('child')}>《儿童个人信息保护规则》</Text>
            ，登录后将为你创建宝宝档案并同步记录。
          </Text>
        </View>
        <View className="disc mt10">
          未同意前不会读取微信头像昵称，也不会采集宝宝信息；宝宝档案仅用于生长曲线与辅食推荐，
          可随时在「我的 - 隐私设置」中导出或删除。
        </View>
      </View>
    </View>
  )
}
