<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(defineProps<{
  data: number[]
  labels?: string[]
  height?: number
  color?: string
  /** 无障碍描述，会写入 <title> */
  summary?: string
}>(), {
  labels: () => [],
  height: 120,
  color: '#8CBE5B',
  summary: ''
})

const W = 320
const uid = useId().replace(/[^a-zA-Z0-9_-]/g, '')
const gradId = computed(() => `grad-${uid}-${props.color.replace('#', '')}`)
const PAD_X = 14
const PAD_TOP = 12
const PAD_BOTTOM = 20

const H = computed(() => props.height + PAD_TOP + PAD_BOTTOM)
const innerW = W - PAD_X * 2
const innerH = computed(() => props.height)

const bounds = computed(() => {
  const values = props.data
  const max = Math.max(...values)
  const min = Math.min(...values)
  const span = max - min || 1
  return { top: max + span * 0.18, bottom: min - span * 0.18 }
})

const x = (index: number) => PAD_X + (innerW * index) / Math.max(1, props.data.length - 1)
const y = (value: number) => {
  const { top, bottom } = bounds.value
  return PAD_TOP + innerH.value - ((value - bottom) / (top - bottom)) * innerH.value
}

const points = computed(() => props.data.map((value, index) => ({ x: x(index), y: y(value), value })))
const linePath = computed(() => points.value.map(p => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '))
const areaPath = computed(() => {
  if (!points.value.length) return ''
  const first = points.value[0]
  const last = points.value[points.value.length - 1]
  const baseline = PAD_TOP + innerH.value
  return `M${first.x},${baseline} L${linePath.value.split(' ').join(' L')} L${last.x},${baseline} Z`
})
const lastPoint = computed(() => points.value[points.value.length - 1])
</script>

<template>
  <svg
    class="trend-chart"
    :viewBox="`0 0 ${W} ${H}`"
    preserveAspectRatio="xMidYMid meet"
    role="img"
    :aria-label="summary || '成长曲线'"
  >
    <title>{{ summary || '成长曲线' }}</title>
    <defs>
      <linearGradient :id="gradId" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" :stop-color="color" stop-opacity="0.22" />
        <stop offset="100%" :stop-color="color" stop-opacity="0" />
      </linearGradient>
    </defs>

    <g stroke="#F0EAE0" stroke-width="1">
      <line :x1="PAD_X" :y1="PAD_TOP" :x2="W - PAD_X" :y2="PAD_TOP" />
      <line :x1="PAD_X" :y1="PAD_TOP + innerH / 2" :x2="W - PAD_X" :y2="PAD_TOP + innerH / 2" />
      <line :x1="PAD_X" :y1="PAD_TOP + innerH" :x2="W - PAD_X" :y2="PAD_TOP + innerH" />
    </g>

    <path :d="areaPath" :fill="`url(#${gradId})`" />
    <polyline
      :points="linePath"
      fill="none"
      :stroke="color"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    />

    <g v-for="(point, index) in points" :key="index">
      <circle :cx="point.x" :cy="point.y" r="2.6" fill="#fff" :stroke="color" stroke-width="1.6" />
    </g>

    <g v-if="lastPoint">
      <circle :cx="lastPoint.x" :cy="lastPoint.y" r="6" :fill="color" fill-opacity="0.14" />
      <circle :cx="lastPoint.x" :cy="lastPoint.y" r="3.4" :fill="color" />
    </g>

    <g v-if="labels.length" fill="#999999" font-size="9" text-anchor="middle">
      <text
        v-for="(label, index) in labels"
        :key="`${label}-${index}`"
        :x="x(index)"
        :y="H - 6"
      >{{ label }}</text>
    </g>
  </svg>
</template>
