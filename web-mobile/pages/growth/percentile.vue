<script setup lang="ts">
import type { PercentileDto } from '~/types/api'
import { toPercentile } from '~/utils/adapters'
import { ageText, monthAge, shortDate } from '~/utils/date'
import { estimateHeightPercentile } from '~/utils/percentile'
import type { PercentileResult } from '~/types/api'

const { token } = useAuth()
const { currentBaby, babyRecords, loading, ensureLoaded } = useSession()
const remote = ref<PercentileResult | null>(null)

onMounted(async () => {
  await ensureLoaded()
  const baby = currentBaby.value
  if (!baby || !token.value) return
  const numericId = Number(baby.id)
  if (!Number.isFinite(numericId)) return
  try {
    const dto = await apiGet<PercentileDto>(`/api/v1/babies/${numericId}/growth/percentiles?indicator=HEIGHT`, token.value)
    remote.value = toPercentile(dto)
  } catch (error) {
    remote.value = null
  }
})

const records = computed(() => babyRecords.value)
const latest = computed(() => records.value[records.value.length - 1])
const result = computed<PercentileResult | null>(() => {
  if (remote.value) return remote.value
  if (!currentBaby.value || !latest.value?.height) return null
  return estimateHeightPercentile(currentBaby.value.gender, latest.value.height, monthAge(currentBaby.value.birthday, latest.value.date))
})

const level = computed(() => {
  const value = result.value?.percentile
  if (value == null) return null
  if (value >= 85) return { label: '偏高', hint: '高于同月龄 85% 的宝宝' }
  if (value >= 50) return { label: '中等偏上', hint: '位于同月龄中位数以上' }
  if (value >= 15) return { label: '中等', hint: '接近同月龄中位数' }
  if (value >= 3) return { label: '中等偏下', hint: '略低于同月龄中位数' }
  return { label: '偏低', hint: '低于同月龄 3% 的宝宝，建议咨询儿保医生' }
})

const history = computed(() => records.value.slice(-4).reverse().map(item => ({
  ...item,
  percentile: item.height && currentBaby.value
    ? estimateHeightPercentile(currentBaby.value.gender, item.height, monthAge(currentBaby.value.birthday, item.date))
    : null
})))

usePageSeo({
  title: '百分位解读 · WHO 2006 身高别年龄',
  description: '按 WHO 2006 儿童生长标准解读宝宝身高百分位、Z 值与 ±1SD 区间，并说明单次测量的局限与记录节奏建议。',
  path: '/growth/percentile',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="百分位解读" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <h1 class="sr-only">百分位解读</h1>
        <div v-if="!currentBaby" class="empty">
          <span class="art"><BaseIcon name="user" tone="green" :size="32" /></span>
          <p class="h3">{{ loading ? '正在同步档案…' : '还没有宝宝档案' }}</p>
          <span class="tiny">创建档案并记录一次身高后即可查看百分位</span>
          <NuxtLink class="btn primary mt12" to="/baby/edit">创建宝宝档案</NuxtLink>
        </div>

        <template v-else>
          <section class="pct-hero">
            <span class="pct-eyebrow">身高别年龄 · WHO 2006</span>
            <div class="pct-main">
              <span class="pct-big num">{{ result ? result.percentile.toFixed(0) : '--' }}</span>
              <span class="pct-unit">P</span>
            </div>
            <div class="pct-level">
              <span class="tag green">{{ level ? level.label : '暂无数据' }}</span>
              <span class="tiny muted">{{ level ? level.hint : '' }}</span>
            </div>
            <p class="pct-sub">
              {{ latest
                ? `${latest.height}cm · ${ageText(currentBaby.birthday)} · ${currentBaby.gender === 'girl' ? '女' : '男'} · ${latest.measure === 'lying' ? '卧位身长' : '立位身高'}`
                : '请先添加一条成长记录' }}
            </p>
          </section>

          <section class="card" aria-label="同龄分布位置">
            <div class="between">
              <h2 class="h3">同龄分布位置</h2>
              <span class="mini-t muted">P3 – P97</span>
            </div>
            <div class="range-bar">
              <span class="fill" />
              <span
                v-if="result"
                class="mark"
                :style="{ left: `${Math.min(97, Math.max(3, result.percentile))}%` }"
              />
            </div>
            <div class="range-lab">
              <span>P3</span><span>P15</span><span>P50</span><span>P85</span><span>P97</span>
            </div>
          </section>

          <div class="stat-quad">
            <div class="q">
              <span class="k">本次测量</span>
              <span class="v num">{{ latest?.height ?? '--' }}<span class="u">cm</span></span>
            </div>
            <div class="q">
              <span class="k">同月龄中位数</span>
              <span class="v num">{{ result ? result.median.toFixed(1) : '--' }}<span class="u">cm</span></span>
            </div>
            <div class="q">
              <span class="k">Z 值</span>
              <span class="v num">{{ result ? (result.z > 0 ? '+' : '') + result.z.toFixed(2) : '--' }}</span>
            </div>
            <div class="q">
              <span class="k">±1SD 区间</span>
              <span class="v num small">{{ result ? `${(result.median - result.sd).toFixed(1)}–${(result.median + result.sd).toFixed(1)}` : '--' }}</span>
            </div>
          </div>

          <p class="label">计算依据</p>
          <div class="card std-card">
            <div class="field"><span class="k">标准</span><span class="v">WHO 2006 儿童生长标准</span></div>
            <div class="field"><span class="k">标准版本</span><span class="v">v1.0 · 2026-10-01 生效</span></div>
            <div class="field"><span class="k">适用月龄</span><span class="v">0–24 月（身长）</span></div>
            <div class="field"><span class="k">测量方式</span><span class="v">{{ latest?.measure === 'standing' ? '立位身高' : '卧位身长' }}</span></div>
            <div class="field"><span class="k">计算来源</span><span class="v"><span class="tag green">{{ remote ? '服务端 LMS' : '本地估算' }}</span></span></div>
          </div>

          <section class="card mt12 interpret">
            <div class="row gap6">
              <BaseIcon name="info" tone="green" :size="15" />
              <h2 class="h3">怎么看这个数字</h2>
            </div>
            <p class="tiny sub mt8">
              百分位表示在 100 个同月龄、同性别宝宝中的相对位置，例如 P63 表示高于约 63% 的同龄宝宝。
              它描述的是「位置」而不是「健康与否」，单次测量受测量方式、时间、姿势影响较大，
              更建议关注连续 3 个月以上的趋势是否稳定在自身通道内。
            </p>
            <div class="divider" />
            <div class="row gap6">
              <BaseIcon name="calendar" tone="green" :size="14" />
              <p class="tiny">建议记录节奏：0–6 月龄每月 1 次，6 月龄后每 2 个月 1 次。</p>
            </div>
          </section>

          <div class="alert danger mt12">
            <BaseIcon name="shield" tone="muted" :size="14" />
            <p>
              本页结果基于公开生长标准的估算，仅用于趋势参考，不构成医学诊断。
              如出现百分位跨两条主百分位线下降、连续下降或伴随喂养困难，请及时就医。
            </p>
          </div>

          <div class="sec">
            <h2 class="h3">历史记录</h2>
            <span class="mini-t muted">{{ records.length }} 条</span>
          </div>

          <div class="card history">
            <div v-for="item in history" :key="item.id" class="h-row">
              <span class="d num">{{ shortDate(item.date) }}</span>
              <span class="v num">{{ item.height ?? '--' }}<span class="u">cm</span></span>
              <span class="p num">{{ item.percentile ? `P${item.percentile.percentile.toFixed(0)}` : '--' }}</span>
              <span class="tag grey">{{ item.measure === 'lying' ? '卧位' : '立位' }}</span>
            </div>
          </div>

          <NuxtLink class="btn ghost block mt16" to="/growth/record">继续记录一次</NuxtLink>

          <NuxtLink class="pct-card mt12" to="/standards">
            <span class="grow">
              <span class="row gap6">
                <BaseIcon name="doc" tone="muted" :size="16" />
                <span class="h3">公开生长标准参考表</span>
              </span>
              <span class="tiny muted mt4">P3 / P50 / P97 身长参考值，可直接分享给家人</span>
            </span>
            <BaseIcon name="chev" tone="muted" :size="14" />
          </NuxtLink>
        </template>
      </div>
    </main>
  </div>
</template>
