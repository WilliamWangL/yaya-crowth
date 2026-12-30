export type Gender = 'boy' | 'girl'

export type MeasureMethod = 'lying' | 'standing'

export interface Baby {
  id: string
  name: string
  gender: Gender
  /** YYYY-MM-DD */
  birthday: string
  birthHeight?: number
  birthWeight?: number
  /** 父母身高，仅用于遗传靶身高参考 */
  fatherHeight?: number | null
  motherHeight?: number | null
  /** 头像底色序号 0-5 */
  tone: number
  relation: string
}

export interface GrowthRecord {
  id: string
  babyId: string
  /** YYYY-MM-DD */
  date: string
  height?: number
  weight?: number
  head?: number
  measure: MeasureMethod
  note?: string
  recorder: string
  source: 'self' | 'clinic' | 'collab'
}

export type RebateStatus =
  | 'ESTIMATED'
  | 'PENDING'
  | 'CONFIRMED'
  | 'SETTLED'
  | 'WITHDRAWING'
  | 'PAID'
  | 'INVALID'
  | 'REVERSED'

export interface Rebate {
  id: string
  platform: 'taobao' | 'jd' | 'pdd'
  title: string
  orderNo?: string
  /** 订单金额 */
  amount: number
  /** 预估佣金 */
  commission: number
  status: RebateStatus
  /** YYYY-MM-DD HH:mm */
  createdAt: string
  note?: string
}

export type Platform = 'taobao' | 'jd' | 'pdd'

export interface Recipe {
  id: string
  title: string
  /** 起始月龄 */
  monthMin: number
  minutes: number
  tags: string[]
  allergens: string[]
  tone: 1 | 2 | 3 | 4 | 5 | 6
  video?: boolean
  intro: string
  ingredients: { name: string; amount: string }[]
  steps: string[]
  tip?: string
}

export interface Product {
  id: string
  platform: Platform
  title: string
  shop: string
  price: number
  originPrice: number
  commissionRate: number
  sales: string
  tags: string[]
  tone: 1 | 2 | 3 | 4 | 5 | 6
}

export interface AppState {
  authed: boolean
  nickname: string
  babies: Baby[]
  currentBabyId: string
  records: GrowthRecord[]
  favorites: string[]
  rebates: Rebate[]
  /** 提现中的金额 */
  withdrawing: number
  /** 服务端食谱缓存，未登录时为演示数据 */
  recipes: Recipe[]
  /** 服务端商品缓存，未登录时为演示数据 */
  products: Product[]
  /** 服务端钱包汇总，未登录时为 null（由 rebates 推导） */
  wallet: WalletSummary | null
  /** 最近一次远端同步时间戳 */
  syncedAt?: number
}

export interface WalletSummary {
  settled: number
  pending: number
  withdrawing: number
  withdrawable: number
  estimated: number
  minWithdraw: number
}

export interface PercentileResult {
  percentile: number
  z: number
  median: number
  sd: number
  label: string
}
