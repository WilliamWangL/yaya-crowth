import { Text } from '@tarojs/components'
import { REBATE_STATUS } from '../../constants/rebate'
import { RebateStatus } from '../../types'

export default function StatusPill({ status }: { status: RebateStatus }) {
  const meta = REBATE_STATUS[status]
  if (!meta) return null
  return <Text className={`status-pill ${meta.className}`}>{meta.label}</Text>
}
