import { Image } from '@tarojs/components'
import Taro from '@tarojs/taro'
import { ICON_PATHS } from './icons'

export type IconTone = 'ink' | 'muted' | 'green' | 'green500' | 'white' | 'orange' | 'gold'

interface Props {
  name: string
  tone?: IconTone
  /** 设计稿尺寸（px，1px = 2rpx） */
  size?: number
  className?: string
  onClick?: () => void
}

export default function Icon({ name, tone = 'ink', size = 20, className = '', onClick }: Props) {
  const group = ICON_PATHS[name]
  const src = group?.[tone] || group?.ink || group?.muted || group?.green
  if (!src) return null
  return (
    <Image
      className={`icon ${className}`}
      src={src}
      mode="aspectFit"
      style={{ width: Taro.pxTransform(size), height: Taro.pxTransform(size) }}
      onClick={onClick}
    />
  )
}
