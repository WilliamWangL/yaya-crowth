import type {
  Baby,
  BabyDto,
  GrowthRecord,
  GrowthRecordDto,
  PercentileDto,
  PercentileResult,
  Product,
  ProductCardDto,
  Rebate,
  RebateDto,
  Recipe,
  RecipeCardDto,
  RecipeDetailDto,
  WalletSummary,
  WalletSummaryDto
} from '~/types/api'

function num(value: number | null | undefined, fallback = 0): number {
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : fallback
}

/** 由后端自增 id 稳定生成 1-6 的主题色序号 */
export function toneOf(id: number | string): 1 | 2 | 3 | 4 | 5 | 6 {
  const n = Math.abs(Number(id) || 1)
  return ((((n - 1) % 6) + 6) % 6 + 1) as 1 | 2 | 3 | 4 | 5 | 6
}

export function formatDateTime(value?: string | null): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

export function toBaby(dto: BabyDto): Baby {
  return {
    id: String(dto.id),
    name: dto.nickname,
    gender: dto.gender === 'BOY' ? 'boy' : 'girl',
    birthday: dto.birthday,
    birthHeight: dto.birthHeightCm == null ? undefined : num(dto.birthHeightCm),
    birthWeight: dto.birthWeightKg == null ? undefined : num(dto.birthWeightKg),
    tone: toneOf(dto.id),
    relation: dto.relation || '妈妈'
  }
}

export function toRecord(babyId: string, dto: GrowthRecordDto): GrowthRecord {
  const source = (dto.source || 'SELF').toUpperCase()
  return {
    id: String(dto.id),
    babyId,
    date: dto.measuredAt,
    height: dto.heightCm == null ? undefined : num(dto.heightCm),
    weight: dto.weightKg == null ? undefined : num(dto.weightKg),
    head: dto.headCircumferenceCm == null ? undefined : num(dto.headCircumferenceCm),
    measure: dto.measurementType === 'STANDING_HEIGHT' ? 'standing' : 'lying',
    note: dto.remark || undefined,
    recorder: dto.recorder || '妈妈',
    source: source === 'CLINIC' ? 'clinic' : source === 'COLLAB' ? 'collab' : 'self'
  }
}

const LEVEL_LABEL: Record<string, string> = {
  LOW: '偏低',
  LOW_NORMAL: '正常偏低',
  NORMAL: '正常',
  HIGH_NORMAL: '正常偏高',
  HIGH: '偏高'
}

export function toPercentile(dto: PercentileDto): PercentileResult {
  return {
    percentile: num(dto.percentile),
    z: num(dto.zScore),
    median: num(dto.median),
    sd: num(dto.sd),
    label: LEVEL_LABEL[dto.level] || '正常'
  }
}

export function toRecipeCard(dto: RecipeCardDto): Recipe {
  return {
    id: String(dto.id),
    title: dto.title,
    monthMin: dto.monthsMin ?? 6,
    minutes: dto.minutes ?? 15,
    tags: dto.tags || [],
    allergens: dto.allergens || [],
    tone: toneOf(dto.id),
    video: !!dto.videoUrl,
    intro: dto.subtitle || dto.summary || '',
    summary: dto.summary || dto.subtitle || '',
    ingredients: [],
    steps: [],
    tip: undefined,
    coverUrl: dto.coverUrl || undefined
  }
}

export function toRecipeDetail(dto: RecipeDetailDto): Recipe {
  return {
    ...toRecipeCard(dto),
    intro: dto.subtitle || dto.summary || '',
    summary: dto.summary || dto.subtitle || '',
    ingredients: dto.ingredients || [],
    steps: (dto.steps || []).map(step => step.content),
    tip: dto.tip || undefined,
    video: !!dto.videoUrl
  }
}

const PLATFORM_MAP: Record<string, Product['platform']> = {
  TAOBAO: 'taobao',
  JD: 'jd',
  PDD: 'pdd'
}

export function toProduct(dto: ProductCardDto): Product {
  return {
    id: String(dto.id),
    platform: PLATFORM_MAP[(dto.platformCode || '').toUpperCase()] || 'taobao',
    title: dto.title,
    shop: dto.subtitle || dto.platformName || '联盟精选',
    price: num(dto.price),
    originPrice: num(dto.originPrice, num(dto.price)),
    commissionRate: num(dto.commissionRatePercent),
    commissionAmount: num(dto.commissionAmount, num(dto.price) * num(dto.commissionRatePercent) / 100),
    sales: dto.category ? `分类 · ${dto.category}` : '价格以联盟页为准',
    tags: dto.tags || [],
    category: dto.category || undefined,
    tone: toneOf(dto.id)
  }
}

export function toRebate(dto: RebateDto): Rebate {
  return {
    id: String(dto.id),
    platform: PLATFORM_MAP[(dto.platformCode || '').toUpperCase()] || 'taobao',
    title: dto.title,
    orderNo: dto.platformOrderId,
    amount: num(dto.orderAmount, num(dto.amount)),
    commission: num(dto.amount),
    status: (dto.status || 'ESTIMATED') as Rebate['status'],
    createdAt: formatDateTime(dto.createdAt),
    note: undefined
  }
}

export function toWallet(dto: WalletSummaryDto): WalletSummary {
  return {
    settled: num(dto.settledAmount),
    pending: num(dto.pendingAmount),
    withdrawing: num(dto.withdrawingAmount),
    withdrawable: num(dto.withdrawableAmount),
    estimated: num(dto.estimatedAmount),
    minWithdraw: num(dto.minWithdrawAmount, 1)
  }
}
