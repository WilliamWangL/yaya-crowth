import { request } from './request'

export interface PageDto<T> {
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
  fatherHeightCm?: number | null
  motherHeightCm?: number | null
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

export interface GrowthCreateDto {
  recordId: number
  ageDays: number
  percentiles: PercentileDto[]
}

export interface ChartPointDto {
  recordId: number
  measuredAt: string
  value: number
  percentile: number
  median: number
  p3: number
  p97: number
  level: string
}

export interface ChartDto {
  indicator: string
  standardVersion: string
  points: ChartPointDto[]
  latest?: ChartPointDto | null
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

export interface MiniProgramTarget {
  appId: string
  path: string
}

export interface PromotionDto {
  clickId: string
  platform: string
  redirectUrl: string
  /** 需要复制给用户的文本，当前与 redirectUrl 一致 */
  copyText: string
  /** 联盟小程序跳转目标，未配置时为空 */
  miniProgram?: MiniProgramTarget | null
  expiresAt: string
  disclosure: string
  /** 转链状态：READY 可跳转，FAILED 转链失败 */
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
  withdrawalNo: string
  amount: number
  status: string
  method: string
  createdAt: string
}

export interface PlanDto {
  id: number
  code: string
  name: string
  price: number
  periodMonths: number
  benefits: string[]
}

export interface MembershipDto {
  active: boolean
  plan?: PlanDto | null
  expiresAt?: string | null
}

export interface MemberOrderDto {
  orderNo: string
  amount: number
  status: string
  prepayId?: string | null
}

/** 微信登录：demo 模式后端会忽略 code，直接使用 demoOpenid */
export function login(code: string, demoOpenid?: string) {
  return request<LoginDto>('/api/v1/auth/wechat/login', {
    method: 'POST',
    auth: false,
    data: demoOpenid ? { code, demoOpenid } : { code }
  })
}

export function me() {
  return request<UserDto>('/api/v1/users/me')
}

export function listBabies() {
  return request<BabyDto[]>('/api/v1/babies')
}

export interface BabyPayload {
  nickname: string
  gender: 'BOY' | 'GIRL'
  birthday: string
  birthHeightCm?: number
  birthWeightKg?: number
  fatherHeightCm?: number | null
  motherHeightCm?: number | null
  relation?: string
}

export function createBaby(payload: BabyPayload) {
  return request<BabyDto>('/api/v1/babies', { method: 'POST', data: { ...payload } })
}

export function updateBaby(babyId: number, payload: BabyPayload) {
  return request<BabyDto>(`/api/v1/babies/${babyId}`, { method: 'PATCH', data: { ...payload } })
}

export interface GrowthPayload {
  measuredAt: string
  measurementType: 'LYING_LENGTH' | 'STANDING_HEIGHT'
  heightCm?: number
  weightKg?: number
  headCircumferenceCm?: number
  remark?: string
  recorder?: string
  source?: string
}

export function listGrowthRecords(babyId: number, page = 1, pageSize = 100) {
  return request<PageDto<GrowthRecordDto>>(
    `/api/v1/babies/${babyId}/growth-records?page=${page}&pageSize=${pageSize}`
  )
}

export function createGrowthRecord(babyId: number, payload: GrowthPayload) {
  return request<GrowthCreateDto>(`/api/v1/babies/${babyId}/growth-records`, {
    method: 'POST',
    data: { ...payload }
  })
}

export function deleteGrowthRecord(recordId: number) {
  return request<void>(`/api/v1/growth-records/${recordId}`, { method: 'DELETE' })
}

export function getPercentiles(babyId: number, indicator: 'HEIGHT' | 'WEIGHT' | 'HEAD') {
  return request<PercentileDto>(`/api/v1/babies/${babyId}/growth/percentiles?indicator=${indicator}`)
}

export function getChart(babyId: number, indicator: 'HEIGHT' | 'WEIGHT' | 'HEAD' = 'HEIGHT', months = 12) {
  return request<ChartDto>(`/api/v1/babies/${babyId}/growth/chart?indicator=${indicator}&months=${months}`)
}

export function listRecipes(params: { month?: number; q?: string; pageSize?: number } = {}) {
  const search: string[] = []
  if (params.month) search.push(`month=${params.month}`)
  if (params.q) search.push(`q=${encodeURIComponent(params.q)}`)
  search.push(`pageSize=${params.pageSize || 50}`)
  return request<PageDto<RecipeCardDto>>(`/api/v1/recipes?${search.join('&')}`)
}

export function recipeDetail(recipeId: number) {
  return request<RecipeDetailDto>(`/api/v1/recipes/${recipeId}`)
}

export function listProducts(params: { platform?: string; q?: string; pageSize?: number } = {}) {
  const search: string[] = []
  if (params.platform) search.push(`platform=${params.platform}`)
  if (params.q) search.push(`q=${encodeURIComponent(params.q)}`)
  search.push(`pageSize=${params.pageSize || 50}`)
  return request<PageDto<ProductCardDto>>(`/api/v1/products?${search.join('&')}`)
}

export function productDetail(productId: number) {
  return request<ProductCardDto>(`/api/v1/products/${productId}`)
}

export function promotionClick(productId: number, clientRequestId: string) {
  return request<PromotionDto>(`/api/v1/products/${productId}/promotion-click`, {
    method: 'POST',
    data: { source: 'MINIAPP', scene: 'DETAIL', clientRequestId }
  })
}

export function listFavorites(targetType: 'RECIPE' | 'PRODUCT') {
  return request<{ favoriteId: number; targetId: number }[]>(
    `/api/v1/favorites?targetType=${targetType}`
  )
}

export function addFavorite(targetType: 'RECIPE' | 'PRODUCT', targetId: number) {
  return request<{ favoriteId: number; favorited: boolean }>('/api/v1/favorites', {
    method: 'POST',
    data: { targetType, targetId }
  })
}

export function removeFavorite(targetType: 'RECIPE' | 'PRODUCT', targetId: number) {
  return request<void>(`/api/v1/favorites?targetType=${targetType}&targetId=${targetId}`, {
    method: 'DELETE'
  })
}

export function listRebates(status?: string) {
  const suffix = status ? `&status=${status}` : ''
  return request<PageDto<RebateDto>>(`/api/v1/rebates?pageSize=50${suffix}`)
}

export function walletSummary() {
  return request<WalletSummaryDto>('/api/v1/rebates/summary')
}

export function listWithdrawals() {
  return request<PageDto<WithdrawDto>>('/api/v1/withdrawals?pageSize=20')
}

export function createWithdrawal(amount: number, idempotencyKey: string) {
  return request<WithdrawDto>('/api/v1/withdrawals', {
    method: 'POST',
    data: { amount, method: 'WECHAT', accountToken: 'wechat-wallet' },
    headers: { 'Idempotency-Key': idempotencyKey }
  })
}

export function memberPlans() {
  return request<PlanDto[]>('/api/v1/membership/plans')
}

export function myMembership() {
  return request<MembershipDto>('/api/v1/membership/me')
}

export function createMemberOrder(planId: number) {
  return request<MemberOrderDto>('/api/v1/membership/orders', { method: 'POST', data: { planId } })
}
