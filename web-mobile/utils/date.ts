const DAY = 24 * 60 * 60 * 1000

export function parseDate(text: string): Date {
  const [y, m, d] = text.split('-').map(Number)
  return new Date(y, (m || 1) - 1, d || 1)
}

export function toDateText(date: Date): string {
  const p = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())}`
}

export function today(): string {
  return toDateText(new Date())
}

export function daysBetween(from: string, to: string): number {
  return Math.round((parseDate(to).getTime() - parseDate(from).getTime()) / DAY)
}

/** 月龄（按 30.4375 天折算，仅用于展示与本地估算） */
export function monthAge(birthday: string, at: string = today()): number {
  return Math.max(0, daysBetween(birthday, at) / 30.4375)
}

/** 8 月龄 · 11 天 */
export function ageText(birthday: string, at: string = today()): string {
  const days = Math.max(0, daysBetween(birthday, at))
  const months = Math.floor(days / 30.4375)
  const rest = Math.round(days - months * 30.4375)
  if (months < 1) return `${days} 天`
  return `${months} 月龄 · ${rest} 天`
}

/** 11-18 */
export function shortDate(text: string): string {
  const d = parseDate(text)
  return `${d.getMonth() + 1}-${d.getDate()}`
}

/** 2026.11.18 */
export function dotDate(text: string): string {
  return text.replace(/-/g, '.')
}

export function isoNow(): string {
  return new Date().toISOString()
}
