import { BOY_LENGTH, GIRL_LENGTH, type LmsPoint } from '~/utils/percentile'

/** 取某月龄的中位数与标准差（0–72 月线性插值，超出范围取端点） */
function pointAt(gender: 'boy' | 'girl', months: number): LmsPoint {
  const table = gender === 'boy' ? BOY_LENGTH : GIRL_LENGTH
  const m = Math.min(Math.max(months, 0), 72)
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

/** 按当前 Z 值沿 WHO 参考曲线外推某月龄身高，仅用于情景展示 */
export function projectHeight(gender: 'boy' | 'girl', months: number, z: number): number {
  const point = pointAt(gender, months)
  return Math.round((point.median + z * point.sd) * 10) / 10
}
