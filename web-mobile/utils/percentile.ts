/**
 * 本地百分位估算（前端兜底，仅用于演示与 API 不可用时的降级）。
 * 正式结果以服务端 WHO 2006 LMS 计算为准，页面必须展示标准与版本。
 */

export interface LmsPoint {
  month: number
  median: number
  sd: number
}

export const GIRL_LENGTH: LmsPoint[] = [
  { month: 0, median: 49.1, sd: 1.9 },
  { month: 3, median: 59.8, sd: 2.0 },
  { month: 6, median: 65.7, sd: 2.1 },
  { month: 9, median: 70.1, sd: 2.2 },
  { month: 12, median: 74.0, sd: 2.3 },
  { month: 18, median: 80.7, sd: 2.5 },
  { month: 24, median: 86.4, sd: 2.8 },
  { month: 36, median: 95.1, sd: 3.2 },
  { month: 48, median: 102.7, sd: 3.7 },
  { month: 60, median: 109.4, sd: 4.1 },
  { month: 72, median: 115.5, sd: 4.6 }
]

export const BOY_LENGTH: LmsPoint[] = [
  { month: 0, median: 49.9, sd: 1.9 },
  { month: 3, median: 61.4, sd: 2.0 },
  { month: 6, median: 67.6, sd: 2.1 },
  { month: 9, median: 72.0, sd: 2.2 },
  { month: 12, median: 75.7, sd: 2.3 },
  { month: 18, median: 82.3, sd: 2.5 },
  { month: 24, median: 87.8, sd: 2.8 },
  { month: 36, median: 96.5, sd: 3.2 },
  { month: 48, median: 103.9, sd: 3.7 },
  { month: 60, median: 110.6, sd: 4.1 },
  { month: 72, median: 116.9, sd: 4.6 }
]

function interpolate(table: LmsPoint[], month: number): LmsPoint {
  const m = Math.min(Math.max(month, 0), 72)
  for (let i = 0; i < table.length - 1; i += 1) {
    const a = table[i]!
    const b = table[i + 1]!
    if (m >= a.month && m <= b.month) {
      const t = (m - a.month) / (b.month - a.month)
      return {
        month: m,
        median: a.median + (b.median - a.median) * t,
        sd: a.sd + (b.sd - a.sd) * t
      }
    }
  }
  return table[table.length - 1]!
}

/** 标准正态分布累积函数（Abramowitz-Stegun 近似） */
function normalCdf(z: number): number {
  const t = 1 / (1 + 0.2316419 * Math.abs(z))
  const d = 0.3989423 * Math.exp(-z * z / 2)
  const p = d * t * (0.3193815 + t * (-0.3565638 + t * (1.781478 + t * (-1.821256 + t * 1.330274))))
  return z > 0 ? 1 - p : p
}

export interface LocalPercentile {
  percentile: number
  z: number
  median: number
  sd: number
}

export function estimateHeightPercentile(
  gender: 'boy' | 'girl',
  height: number,
  months: number
): LocalPercentile {
  const point = interpolate(gender === 'boy' ? BOY_LENGTH : GIRL_LENGTH, months)
  const z = (height - point.median) / point.sd
  const p = normalCdf(z) * 100
  return {
    percentile: Math.min(99.9, Math.max(0.1, p)),
    z,
    median: point.median,
    sd: point.sd
  }
}

export function geneticTarget(father: number, mother: number, gender: 'boy' | 'girl'): number {
  const base = (father + mother) / 2
  return Math.round((gender === 'boy' ? base + 6.5 : base - 6.5) * 10) / 10
}

/** 供公开标准页展示的参考表（P3 / P50 / P97 近似值） */
export function referenceTable(gender: 'boy' | 'girl'): {
  month: number
  p3: number
  p50: number
  p97: number
}[] {
  return (gender === 'boy' ? BOY_LENGTH : GIRL_LENGTH).map(point => ({
    month: point.month,
    p3: Math.round((point.median - 1.881 * point.sd) * 10) / 10,
    p50: Math.round(point.median * 10) / 10,
    p97: Math.round((point.median + 1.881 * point.sd) * 10) / 10
  }))
}
