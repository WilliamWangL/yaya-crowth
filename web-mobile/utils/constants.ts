import type { Platform, RebateStatus } from '~/types/api'

export interface RebateStatusMeta {
  label: string
  className: string
  hint: string
}

export const REBATE_STATUS: Record<RebateStatus, RebateStatusMeta> = {
  ESTIMATED: { label: '预估 · 不可提现', className: 'status-estimated', hint: '订单已创建但尚未付款，金额仅作参考' },
  PENDING: { label: '待确认', className: 'status-pending', hint: '联盟已记录订单，需确认收货后进入结算' },
  CONFIRMED: { label: '已确认', className: 'status-confirmed', hint: '已确认收货，等待联盟结算周期' },
  SETTLED: { label: '已结算', className: 'status-settled', hint: '佣金已结算，计入可提现余额' },
  WITHDRAWING: { label: '提现中', className: 'status-withdrawing', hint: '提现申请审核中，到账前不可重复提现' },
  PAID: { label: '已到账', className: 'status-paid', hint: '已打款至微信零钱' },
  INVALID: { label: '已失效', className: 'status-invalid', hint: '订单取消 / 退款 / 超出归因窗口，佣金失效' },
  REVERSED: { label: '已冲正', className: 'status-reversed', hint: '售后或风控命中，钱包流水已追加冲正记录' }
}

export const PLATFORM: Record<Platform, { label: string; className: string; fullName: string }> = {
  taobao: { label: '淘宝', className: 'pf tao', fullName: '淘宝联盟' },
  jd: { label: '京东', className: 'pf jd', fullName: '京东联盟' },
  pdd: { label: '拼多多', className: 'pf pdd', fullName: '多多进宝' }
}

export const PLATFORM_TABS: { key: 'all' | Platform; label: string }[] = [
  { key: 'all', label: '全部' },
  { key: 'taobao', label: '淘宝' },
  { key: 'jd', label: '京东' },
  { key: 'pdd', label: '拼多多' }
]

export const PLATFORM_QUERY: Record<Platform, string> = {
  taobao: 'TAOBAO',
  jd: 'JD',
  pdd: 'PDD'
}

/** 可提现 = 已结算 - 提现中 */
export function withdrawableAmount(settled: number, withdrawing: number): number {
  return Math.max(0, Math.round((settled - withdrawing) * 100) / 100)
}

export function money(value: number | null | undefined): string {
  return Number(value || 0).toFixed(2)
}
