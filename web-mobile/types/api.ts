/** 后端统一响应与 C 端 DTO（与 server 端 record 定义保持一致） */

export interface Envelope<T> {
  code: string
  message: string
  data: T
  traceId?: string
}

export interface PageResult<T> {
  records: T[]
  page: number
  pageSize: number
  total: number
}

export interface UserDto {
  id: number
  nickname: string
  avatarUrl?: string | null
  phone?: string | null
}

export interface LoginDto {
  accessToken: string
  refreshToken: string
  expiresIn: number
  user: UserDto
}

export interface BabyDto {
  id: number
  nickname: string
  gender: 'BOY' | 'GIRL'
  birthday: string
  birthHeightCm?: number | null
  birthWeightKg?: number | null
  relation?: string | null
  avatarUrl?: string | null
  ageDays: number
  ageMonths: number
}

export interface PercentileDto {
  indicator: string
  value: number
  zScore: number
  percentile: number
  median: number
  sd: number
  p3: number
  p97: number
  status: string
  level: string
  standardVersion: string
  method: string
  recordId?: number | null
  measuredAt?: string | null
  ageDays: number
  ageMonths: number
}

export interface GrowthRecordDto {
  id: number
  measuredAt: string
  measurementType: 'LYING_LENGTH' | 'STANDING_HEIGHT'
  heightCm?: number | null
  weightKg?: number | null
  headCircumferenceCm?: number | null
  remark?: string | null
  recorder?: string | null
  source?: string | null
  createdAt?: string | null
  ageDays: number
  percentiles: PercentileDto[]
}

export interface RecipeCardDto {
  id: number
  title: string
  subtitle?: string | null
  monthsMin: number
  minutes: number
  difficulty?: string | null
  tags: string[]
  allergens: string[]
  favorited: boolean
  summary?: string | null
  coverUrl?: string | null
  videoUrl?: string | null
}

export interface RecipeDetailDto extends RecipeCardDto {
  tip?: string | null
  ingredients: { name: string; amount: string }[]
  steps: { stepNo: number; content: string }[]
}

export interface ProductCardDto {
  id: number
  platformCode: string
  platformName: string
  title: string
  subtitle?: string | null
  imageUrl?: string | null
  price: number
  originPrice: number
  commissionRatePercent: number
  commissionAmount: number
  category?: string | null
  tags: string[]
}

export interface PromotionDto {
  clickId: string
  platform: string
  redirectUrl: string
  copyText: string
  /** 后端 302 中转地址，Web 端拿它直接跳转 */
  jumpUrl: string
  miniProgram?: { appId: string; path: string } | null
  expiresAt: string
  disclosure: string
  status: 'READY' | 'FAILED' | 'CREATED'
}

export interface RebateDto {
  id: number
  platformCode?: string | null
  platformOrderId: string
  title: string
  orderAmount?: number | null
  amount: number
  status: string
  availableAt?: string | null
  createdAt: string
}

export interface WalletSummaryDto {
  settledAmount: number
  pendingAmount: number
  withdrawingAmount: number
  withdrawableAmount: number
  estimatedAmount: number
  minWithdrawAmount: number
}

export interface WithdrawDto {
  id: number
  withdrawalNo: string
  amount: number
  status: string
  createdAt: string
}

export interface FavoriteItemDto {
  favoriteId: number
  targetId: number
}

export interface PlanDto {
  id: number
  name: string
  periodMonths: number
  price: number
  benefits: string[]
}

export interface MembershipDto {
  active: boolean
  expiresAt?: string | null
  planName?: string | null
}

export interface MemberOrderDto {
  orderNo: string
  amount: number
  status: string
}

/* ---------- 视图模型 ---------- */

export type Gender = 'boy' | 'girl'
export type MeasureMethod = 'lying' | 'standing'
export type Platform = 'taobao' | 'jd' | 'pdd'
export type RebateStatus =
  | 'ESTIMATED'
  | 'PENDING'
  | 'CONFIRMED'
  | 'SETTLED'
  | 'WITHDRAWING'
  | 'PAID'
  | 'INVALID'
  | 'REVERSED'

export interface Baby {
  id: string
  name: string
  gender: Gender
  birthday: string
  birthHeight?: number
  birthWeight?: number
  tone: number
  relation: string
}

export interface GrowthRecord {
  id: string
  babyId: string
  date: string
  height?: number
  weight?: number
  head?: number
  measure: MeasureMethod
  note?: string
  recorder: string
  source: 'self' | 'clinic' | 'collab'
}

export interface Recipe {
  id: string
  title: string
  monthMin: number
  minutes: number
  tags: string[]
  allergens: string[]
  tone: 1 | 2 | 3 | 4 | 5 | 6
  video?: boolean
  intro: string
  summary: string
  ingredients: { name: string; amount: string }[]
  steps: string[]
  tip?: string
  coverUrl?: string
}

export interface Product {
  id: string
  platform: Platform
  title: string
  shop: string
  price: number
  originPrice: number
  commissionRate: number
  commissionAmount: number
  sales: string
  tags: string[]
  category?: string
  tone: 1 | 2 | 3 | 4 | 5 | 6
}

export interface Rebate {
  id: string
  platform: Platform
  title: string
  orderNo?: string
  amount: number
  commission: number
  status: RebateStatus
  createdAt: string
  note?: string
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
