import { Canvas } from '@tarojs/components'
import Taro from '@tarojs/taro'
import { useEffect, useRef, useState } from 'react'
import './index.scss'

interface Props {
  data: number[]
  labels?: string[]
  /** 设计稿高度（px） */
  height?: number
  color?: string
  reference?: number
  referenceLabel?: string
  showGrid?: boolean
}

let seed = 0

export default function LineChart({
  data,
  labels,
  height = 110,
  color = '#8CBE5B',
  reference,
  referenceLabel,
  showGrid = true
}: Props) {
  const idRef = useRef<string>('')
  if (!idRef.current) {
    seed += 1
    idRef.current = `yc${seed}`
  }
  const [ready, setReady] = useState(false)

  useEffect(() => {
    const timer = setTimeout(() => setReady(true), 50)
    return () => clearTimeout(timer)
  }, [])

  useEffect(() => {
    if (!ready || data.length < 2) return
    Taro.nextTick(() => {
      const query = Taro.createSelectorQuery()
      query
        .select(`#${idRef.current}`)
        .fields({ node: true, size: true })
        .exec(res => {
          const item = res && res[0]
          if (!item || !item.node) return
          const canvas = item.node
          const ctx = canvas.getContext('2d')
          if (!ctx) return
          const dpr = (Taro.getWindowInfo ? Taro.getWindowInfo().pixelRatio : 2) || 2
          // H5 下 fields({size}) 可能拿不到尺寸，回退到实际布局尺寸
          const rect = typeof canvas.getBoundingClientRect === 'function' ? canvas.getBoundingClientRect() : null
          const w = Number(item.width) || (rect ? rect.width : 0)
          const h = Number(item.height) || (rect ? rect.height : 0)
          if (!Number.isFinite(w) || !Number.isFinite(h) || w <= 0 || h <= 0) return
          canvas.width = Math.round(w * dpr)
          canvas.height = Math.round(h * dpr)
          ctx.scale(dpr, dpr)
          ctx.clearRect(0, 0, w, h)

          const padX = 12
          const padTop = 10
          const padBottom = labels ? 18 : 8
          const innerW = w - padX * 2
          const innerH = h - padTop - padBottom

          const max = Math.max(...data, reference ?? -Infinity)
          const min = Math.min(...data, reference ?? Infinity)
          const span = max - min || 1
          const top = max + span * 0.18
          const bottom = min - span * 0.18
          const x = (i: number) => padX + (innerW * i) / (data.length - 1)
          const y = (v: number) => padTop + innerH - ((v - bottom) / (top - bottom)) * innerH

          if (showGrid) {
            ctx.strokeStyle = '#F0EAE0'
            ctx.lineWidth = 1
            for (let i = 0; i <= 3; i += 1) {
              const gy = padTop + (innerH * i) / 3
              ctx.beginPath()
              ctx.moveTo(padX, gy)
              ctx.lineTo(w - padX, gy)
              ctx.stroke()
            }
          }

          if (typeof reference === 'number') {
            ctx.save()
            ctx.strokeStyle = '#C7E4A6'
            ctx.setLineDash([4, 3])
            ctx.lineWidth = 1
            ctx.beginPath()
            ctx.moveTo(padX, y(reference))
            ctx.lineTo(w - padX, y(reference))
            ctx.stroke()
            ctx.restore()
            if (referenceLabel) {
              ctx.fillStyle = '#999999'
              ctx.font = '9px sans-serif'
              ctx.textAlign = 'right'
              ctx.fillText(referenceLabel, w - padX, y(reference) - 4)
            }
          }

          // 面积
          const grad = ctx.createLinearGradient(0, padTop, 0, padTop + innerH)
          grad.addColorStop(0, 'rgba(95,185,138,.20)')
          grad.addColorStop(1, 'rgba(95,185,138,0)')
          ctx.beginPath()
          ctx.moveTo(x(0), padTop + innerH)
          data.forEach((v, i) => ctx.lineTo(x(i), y(v)))
          ctx.lineTo(x(data.length - 1), padTop + innerH)
          ctx.closePath()
          ctx.fillStyle = grad
          ctx.fill()

          // 折线
          ctx.strokeStyle = color
          ctx.lineWidth = 2
          ctx.lineJoin = 'round'
          ctx.lineCap = 'round'
          ctx.beginPath()
          data.forEach((v, i) => {
            if (i === 0) {
              ctx.moveTo(x(i), y(v))
            } else {
              const px = x(i - 1)
              const py = y(data[i - 1])
              const cx = (px + x(i)) / 2
              ctx.bezierCurveTo(cx, py, cx, y(v), x(i), y(v))
            }
          })
          ctx.stroke()

          // 数据点
          data.forEach((v, i) => {
            const last = i === data.length - 1
            ctx.beginPath()
            ctx.arc(x(i), y(v), last ? 4 : 2.6, 0, Math.PI * 2)
            ctx.fillStyle = last ? '#F9A868' : '#fff'
            ctx.fill()
            ctx.lineWidth = last ? 2.2 : 1.6
            ctx.strokeStyle = last ? '#fff' : color
            ctx.stroke()
          })

          if (labels && labels.length === data.length) {
            ctx.fillStyle = '#C4C4BC'
            ctx.font = '9px sans-serif'
            ctx.textAlign = 'center'
            labels.forEach((label, i) => {
              ctx.fillText(label, x(i), h - 4)
            })
          }
        })
    })
  }, [ready, data.join(','), labels ? labels.join(',') : '', reference, color])

  return (
    <Canvas
      type="2d"
      id={idRef.current}
      canvasId={idRef.current}
      className="line-chart"
      style={{ height: Taro.pxTransform(height) }}
    />
  )
}
