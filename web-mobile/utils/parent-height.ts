import type { BabyDto } from '~/types/api'

/** 后端已返回父母身高，通用 DTO 类型待统一补齐字段 */
export type BabyDtoWithParents = BabyDto & {
  fatherHeightCm?: number | null
  motherHeightCm?: number | null
}

export interface ParentHeight {
  fatherHeight?: number
  motherHeight?: number
}

function cm(value: number | null | undefined): number | undefined {
  if (value == null) return undefined
  const parsed = Number(value)
  return Number.isFinite(parsed) ? parsed : undefined
}

/** 从 BabyDto 中提取父母身高，缺省时返回 undefined，避免伪造靶身高 */
export function parentsOf(dto: BabyDtoWithParents): ParentHeight {
  return {
    fatherHeight: cm(dto.fatherHeightCm),
    motherHeight: cm(dto.motherHeightCm)
  }
}
