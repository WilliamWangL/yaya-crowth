import Taro from '@tarojs/taro'
import { Text, View } from '@tarojs/components'
import { ReactNode } from 'react'
import Icon from '../Icon'
import './index.scss'

interface Props {
  title?: string
  titleClassName?: string
  back?: boolean
  left?: ReactNode
  right?: ReactNode
  align?: 'center' | 'left'
  transparent?: boolean
  bg?: string
  onBack?: () => void
}

let cachedStatusBar = 20

function statusBarHeight(): number {
  try {
    const info = Taro.getWindowInfo ? Taro.getWindowInfo() : Taro.getSystemInfoSync()
    cachedStatusBar = info.statusBarHeight || cachedStatusBar
  } catch (e) {
    // 保留上一次取值
  }
  return cachedStatusBar
}

export default function NavBar({
  title,
  titleClassName = '',
  back = false,
  left,
  right,
  align = 'center',
  transparent = false,
  bg,
  onBack
}: Props) {
  const handleBack = () => {
    if (onBack) {
      onBack()
      return
    }
    const pages = Taro.getCurrentPages()
    if (pages.length > 1) {
      Taro.navigateBack()
    } else {
      Taro.switchTab({ url: '/pages/index/index' })
    }
  }

  return (
    <View
      className={`navbar ${transparent ? 'transparent' : ''}`}
      style={{ paddingTop: `${statusBarHeight()}px`, background: bg || undefined }}
    >
      <View className="navbar-inner">
        <View className={`nav-side ${align === 'left' && !back && !left ? 'empty' : ''}`}>
          {back ? (
            <View className="nav-btn" onClick={handleBack}>
              <Icon name="back" tone="ink" size={20} />
            </View>
          ) : left}
        </View>
        {title ? <Text className={`nav-title ${align === 'left' ? 'left' : ''} ${titleClassName}`}>{title}</Text> : <View className="grow" />}
        <View className="nav-side right">{right}</View>
      </View>
    </View>
  )
}
