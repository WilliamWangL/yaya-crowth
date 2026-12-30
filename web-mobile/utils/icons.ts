/**
 * 图标清单：与 miniapp/src/assets/icons 导出的 PNG 一一对应。
 * 端上按 `{name}-{tone}.png` 取图，缺失色调回落到 green → muted → ink，
 * 与小程序 Icon 组件的回落顺序保持一致。
 */
export const ICON_TONES: Record<string, string[]> = {
  'arrow-down': ['ink', 'muted'],
  back: ['ink'],
  bag: ['green', 'muted'],
  bell: ['ink'],
  bowl: ['green', 'muted'],
  calendar: ['green', 'muted'],
  camera: ['muted'],
  check: ['green', 'white'],
  chev: ['green', 'muted', 'white'],
  clock: ['muted'],
  close: ['ink', 'muted'],
  doc: ['muted'],
  edit: ['muted'],
  external: ['green', 'white'],
  filter: ['green', 'muted'],
  gear: ['muted'],
  grid: ['muted'],
  growth: ['green', 'muted'],
  heart: ['muted', 'orange'],
  home: ['green', 'muted'],
  info: ['green', 'muted'],
  leaf: ['green', 'white'],
  lock: ['muted'],
  play: ['white'],
  plus: ['green', 'white'],
  scan: ['white'],
  search: ['muted', 'white'],
  share: ['muted'],
  shield: ['green', 'white'],
  sparkle: ['green', 'orange'],
  trophy: ['gold'],
  user: ['green', 'muted'],
  video: ['muted'],
  wallet: ['green', 'ink']
}

const FALLBACK_ORDER = ['green', 'muted', 'ink', 'white', 'orange', 'gold']

/** 解析为 public/icons 下的具体文件路径，找不到时返回空串 */
export function resolveIcon(name: string, tone = 'ink'): string {
  const tones = ICON_TONES[name]
  if (!tones) return ''
  if (tones.includes(tone)) return `/icons/${name}-${tone}.png`
  const fallback = FALLBACK_ORDER.find(item => tones.includes(item)) || tones[0]
  return `/icons/${name}-${fallback}.png`
}
