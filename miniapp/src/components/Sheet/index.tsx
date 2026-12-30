import { Text, View } from '@tarojs/components'
import { ReactNode } from 'react'
import Icon from '../Icon'
import './index.scss'

interface Props {
  open: boolean
  title?: string
  children: ReactNode
  footer?: ReactNode
  onClose: () => void
  closable?: boolean
}

export default function Sheet({ open, title, children, footer, onClose, closable = true }: Props) {
  if (!open) return null
  return (
    <View className="sheet-root">
      <View className="dim" onClick={onClose} />
      <View className="sheet">
        <View className="grab" />
        {title ? (
          <View className="sheet-h">
            <Text className="h3">{title}</Text>
            {closable ? (
              <View className="nav-btn" onClick={onClose}>
                <Icon name="close" tone="muted" size={16} />
              </View>
            ) : null}
          </View>
        ) : null}
        <View className="sheet-body">{children}</View>
        {footer ? <View className="sheet-foot">{footer}</View> : null}
      </View>
    </View>
  )
}
