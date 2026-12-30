<script setup lang="ts">
import { ageText, dotDate, monthAge, shortDate } from '~/utils/date'
import { estimateHeightPercentile } from '~/utils/percentile'

type Metric = 'height' | 'weight' | 'head'

const METRIC_LABEL: Record<Metric, string> = { height: '身高', weight: '体重', head: '头围' }
const METRIC_UNIT: Record<Metric, string> = { height: 'cm', weight: 'kg', head: 'cm' }

const { currentBaby, babyRecords, loading, ensureLoaded } = useSession()
const metric = ref<Metric>('height')

onMounted(() => { ensureLoaded() })

const records = computed(() => babyRecords.value.slice().reverse())
const latest = computed(() => records.value[0])
const months = computed(() => (currentBaby.value ? monthAge(currentBaby.value.birthday) : 0))
const percentile = computed(() => {
  if (!currentBaby.value || !latest.value?.height) return null
  return estimateHeightPercentile(currentBaby.value.gender, latest.value.height, months.value)
})

const series = computed(() => {
  return records.value
    .filter(item => (metric.value === 'head' ? !!item.head : metric.value === 'height' ? !!item.height : !!item.weight))
    .slice(0, 6)
    .reverse()
})
const chartValues = computed(() => series.value.map(item => (
  metric.value === 'height' ? item.height! : metric.value === 'weight' ? item.weight! : item.head!
)))
const chartLabels = computed(() => series.value.map(item => shortDate(item.date)))
const latestValue = computed(() => (latest.value
  ? metric.value === 'height' ? latest.value.height : metric.value === 'weight' ? latest.value.weight : latest.value.head
  : undefined))

usePageSeo({
  title: '成长记录 · 身高体重头围曲线',
  description: '查看宝宝的成长曲线、最近一次测量与百分位解读，支持身高、体重、头围三个指标切换。',
  path: '/growth',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="成长">
      <template #right>
        <NuxtLink class="nav-btn" to="/growth/record" aria-label="记录身高体重">
          <BaseIcon name="plus" tone="green" :size="21" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <div v-if="!currentBaby" class="empty">
          <span class="art"><BaseIcon name="user" tone="green" :size="32" /></span>
          <p class="h3">{{ loading ? '正在同步档案…' : '还没有宝宝档案' }}</p>
          <span class="tiny">创建档案后才能记录身高体重与查看百分位</span>
          <NuxtLink class="btn primary mt12" to="/baby/edit">创建宝宝档案</NuxtLink>
        </div>

        <template v-else>
          <div class="baby-line">
            <span class="ava sm">{{ currentBaby.name.slice(0, 1) }}</span>
            <div class="grow">
              <div class="row gap6">
                <h1 class="h3">{{ currentBaby.name }}</h1>
                <span class="tag green">{{ ageText(currentBaby.birthday) }}</span>
              </div>
              <span class="mini-t muted">最近记录 {{ latest ? dotDate(latest.date) : '暂无' }}</span>
            </div>
            <NuxtLink class="btn xs line" to="/baby/edit">宝宝档案</NuxtLink>
          </div>

          <section class="card chart-card" aria-label="成长曲线">
            <div class="between">
              <div class="seg mini grow" role="tablist" aria-label="切换指标">
                <button
                  v-for="key in (Object.keys(METRIC_LABEL) as Metric[])"
                  :key="key"
                  type="button"
                  class="s"
                  :class="{ on: metric === key }"
                  role="tab"
                  :aria-selected="metric === key"
                  @click="metric = key"
                >
                  {{ METRIC_LABEL[key] }}
                </button>
              </div>
            </div>

            <div class="chart-value">
              <span class="v num">{{ latestValue ?? '--' }}</span>
              <span class="unit">{{ METRIC_UNIT[metric] }}</span>
              <NuxtLink v-if="percentile && metric === 'height'" class="pct-badge" to="/growth/percentile">
                <span>P{{ percentile.percentile.toFixed(0) }}</span>
                <BaseIcon name="chev" tone="green" :size="12" />
              </NuxtLink>
            </div>

            <TrendChart
              v-if="chartValues.length >= 2"
              :data="chartValues"
              :labels="chartLabels"
              :height="130"
              :summary="`${currentBaby.name}最近 ${chartValues.length} 次${METRIC_LABEL[metric]}记录`"
            />
            <div v-else class="empty-chart">
              <span class="tiny muted">记录两次以上可生成曲线</span>
            </div>

            <p class="std-note">
              <BaseIcon name="info" tone="muted" :size="12" />
              <span>标准：WHO 2006 生长标准 · 版本 v1.0 · 卧位测量；结果仅作参考，不构成医学诊断。</span>
            </p>
          </section>

          <NuxtLink class="pct-card" to="/growth/percentile">
            <span class="grow">
              <span class="row gap6">
                <BaseIcon name="trophy" tone="gold" :size="16" />
                <span class="h3">百分位解读</span>
              </span>
              <span class="tiny muted mt4">同龄同性别宝宝的相对位置，单次测量只做趋势参考</span>
            </span>
            <span class="pct-num">
              <span class="big num">{{ percentile ? percentile.percentile.toFixed(0) : '--' }}</span>
              <span class="small">P</span>
            </span>
            <BaseIcon name="chev" tone="muted" :size="14" />
          </NuxtLink>

          <NuxtLink class="ref-card" to="/growth/height">
            <span class="ref-ic"><BaseIcon name="trophy" tone="gold" :size="18" /></span>
            <span class="grow">
              <span class="h3">身高参考</span>
              <span class="tiny muted mt4">遗传靶身高与 2 / 3 / 5 岁成长轨迹情景</span>
            </span>
            <BaseIcon name="chev" tone="muted" :size="14" />
          </NuxtLink>

          <div class="sec">
            <h2 class="h3">全部记录</h2>
            <span class="mini-t muted">{{ records.length }} 条</span>
          </div>

          <div v-if="records.length === 0" class="empty">
            <span class="art"><BaseIcon name="calendar" tone="green" :size="32" /></span>
            <p class="h3">还没有成长记录</p>
            <span class="tiny">建议 0–6 月龄每月记录一次，6 月龄后每 2 个月一次</span>
          </div>

          <div v-else class="card record-list">
            <article v-for="item in records" :key="item.id" class="record-row">
              <div class="date-col">
                <span class="d">{{ shortDate(item.date) }}</span>
                <span class="y">{{ item.date.slice(0, 4) }}</span>
              </div>
              <div class="line-col">
                <span class="dot" />
                <span class="line" />
              </div>
              <div class="grow">
                <div class="row gap8">
                  <span v-if="item.height" class="val">{{ item.height }}<span class="u">cm</span></span>
                  <span v-if="item.weight" class="val">{{ item.weight }}<span class="u">kg</span></span>
                  <span v-if="item.head" class="val soft">{{ item.head }}<span class="u">cm</span></span>
                </div>
                <div class="row gap6 mt4">
                  <span class="tag grey">{{ item.measure === 'lying' ? '卧位' : '立位' }}</span>
                  <span class="mini-t muted">
                    {{ item.source === 'clinic' ? '体检' : item.source === 'collab' ? '协作者记录' : '自己记录' }} · {{ item.recorder }}
                  </span>
                </div>
                <span v-if="item.note" class="note">{{ item.note }}</span>
              </div>
            </article>
          </div>

          <p class="disc mt12">
            身长 / 身高在 2 岁前建议卧位测量，2 岁后立位测量；切换方式会产生约 0.7cm 的系统差异，解读曲线时需保持一致。
          </p>
        </template>
      </div>
    </main>

    <button type="button" class="fab" aria-label="记录身高体重" @click="navigateTo('/growth/record')">
      <BaseIcon name="plus" tone="white" :size="24" />
    </button>
  </div>
</template>
