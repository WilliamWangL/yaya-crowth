<script setup lang="ts">
import { dotDate, monthAge } from '~/utils/date'
import { projectHeight } from '~/utils/height-reference'
import { estimateHeightPercentile, geneticTarget } from '~/utils/percentile'

const SCENARIOS = [
  { label: '2 岁', months: 24, band: 2.5 },
  { label: '3 岁', months: 36, band: 3 },
  { label: '5 岁', months: 60, band: 3.5 }
]

const { currentBaby, babyRecords, loading, ensureLoaded } = useSession()
const refreshing = ref(false)
const notice = ref('')

onMounted(() => { ensureLoaded() })

const records = computed(() => babyRecords.value)
const latest = computed(() => records.value.slice().reverse().find(item => item.height != null))
const months = computed(() => (currentBaby.value && latest.value?.height
  ? monthAge(currentBaby.value.birthday, latest.value.date)
  : 0))
const pct = computed(() => (currentBaby.value && latest.value?.height
  ? estimateHeightPercentile(currentBaby.value.gender, latest.value.height, months.value)
  : null))

const father = computed(() => currentBaby.value?.fatherHeight)
const mother = computed(() => currentBaby.value?.motherHeight)
const hasParents = computed(() => father.value != null && mother.value != null)
const target = computed(() => {
  if (!currentBaby.value || father.value == null || mother.value == null) return null
  return geneticTarget(father.value, mother.value, currentBaby.value.gender)
})
const formula = computed(() => (currentBaby.value?.gender === 'boy'
  ? '男童公式（父 + 母 + 13）÷ 2'
  : '女童公式（父 + 母 − 13）÷ 2'))

const scenarios = computed(() => {
  if (!currentBaby.value || !pct.value) return []
  const gender = currentBaby.value.gender
  const z = pct.value.z
  return SCENARIOS.map(item => {
    const value = projectHeight(gender, item.months, z)
    return {
      ...item,
      range: `${(value - item.band).toFixed(0)} – ${(value + item.band).toFixed(0)} cm`
    }
  })
})

const heightCount = computed(() => records.value.filter(item => item.height != null).length)
const lastDate = computed(() => (latest.value ? dotDate(latest.value.date) : '暂无记录'))

async function regenerate() {
  refreshing.value = true
  notice.value = ''
  try {
    await ensureLoaded(true)
    notice.value = '参考已更新'
  } finally {
    refreshing.value = false
  }
}

usePageSeo({
  title: '身高参考 · 遗传靶身高与成长轨迹',
  description: '根据父母身高估算遗传靶身高参考区间，并按当前身高百分位沿 WHO 2006 标准展示 2 / 3 / 5 岁情景，仅作粗略参考。',
  path: '/growth/height',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="身高参考" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom height-ref">
        <h1 class="sr-only">身高参考</h1>

        <div v-if="!currentBaby" class="empty">
          <span class="art"><BaseIcon name="user" tone="green" :size="32" /></span>
          <p class="h3">{{ loading ? '正在同步档案…' : '还没有宝宝档案' }}</p>
          <span class="tiny">创建档案并填写父母身高后即可查看身高参考</span>
          <NuxtLink class="btn primary mt12" to="/baby/edit">创建宝宝档案</NuxtLink>
        </div>

        <template v-else>
          <div class="alert warn">
            <BaseIcon name="info" tone="muted" :size="15" />
            <span>以下为基于标准数据与父母身高的粗略参考，不是医学预测，不保证成年身高。</span>
          </div>

          <p class="label">遗传靶身高参考</p>
          <div v-if="target != null" class="card target-card">
            <div class="between target-head">
              <div>
                <p class="mini-t muted">{{ formula }}</p>
                <p class="target-value">
                  <span class="num">{{ target.toFixed(1) }}</span>
                  <span class="tiny muted">cm</span>
                </p>
                <p class="target-range">参考区间 {{ (target - 5).toFixed(1) }} – {{ (target + 5).toFixed(1) }} cm（±5 cm）</p>
              </div>
              <span class="tag gold">群体参考</span>
            </div>
            <div class="divider" />
            <div class="between parents-line">
              <span>父亲 {{ father }} cm</span>
              <span>母亲 {{ mother }} cm</span>
              <span>输入完整度 100%</span>
            </div>
          </div>
          <div v-else class="card target-empty">
            <div class="row gap8">
              <BaseIcon name="info" tone="muted" :size="16" />
              <span class="h3">还没有父母身高</span>
            </div>
            <p class="tiny muted mt6">补充父亲与母亲身高后，可计算遗传靶身高参考；未填写时不会伪造结果。</p>
            <NuxtLink class="btn primary sm mt10" to="/baby/edit">去补充父母身高</NuxtLink>
          </div>

          <p class="label">成长轨迹情景参考</p>
          <div class="card scenario-card">
            <template v-if="scenarios.length">
              <div v-for="item in scenarios" :key="item.label" class="between scenario-row">
                <span class="scenario-age">{{ item.label }}</span>
                <span class="scenario-range num">{{ item.range }}</span>
              </div>
              <div class="between scenario-row adult">
                <span class="scenario-age">成年</span>
                <span class="scenario-range num">
                  {{ target != null ? `${(target - 5).toFixed(0)} – ${(target + 5).toFixed(0)} cm` : '补充父母身高后显示' }}
                </span>
              </div>
              <p class="std-note">
                <BaseIcon name="info" tone="muted" :size="12" />
                <span>
                  按当前 P{{ pct ? pct.percentile.toFixed(0) : '--' }} 沿 WHO 2006 身长/身高曲线延伸，
                  仅展示情景，非临床验证模型。
                </span>
              </p>
            </template>
            <div v-else class="scenario-empty">
              <p class="tiny muted">记录一次身高后，可查看 2 / 3 / 5 岁的轨迹情景。</p>
              <NuxtLink class="btn ghost sm mt10" to="/growth/record">去记录身高</NuxtLink>
            </div>
          </div>

          <div class="card tint basis-card mt12">
            <div class="between">
              <span class="tiny muted">参考版本</span>
              <span class="tiny muted">规则 v1.0 · {{ lastDate }} 生成</span>
            </div>
            <div class="between mt6">
              <span class="tiny muted">数据依据</span>
              <span class="tiny muted">{{ heightCount }} 条测量 · WHO 2006 · {{ hasParents ? '父母身高' : '未填父母身高' }}</span>
            </div>
          </div>

          <p v-if="notice" class="tiny green mt10" role="status">{{ notice }}</p>

          <p class="disc mt12">
            遗传靶身高为人群层面的粗略参考。若生长曲线持续偏离或出现喂养困难，请咨询儿科或儿童保健专业人员。
          </p>
        </template>
      </div>
    </main>

    <div v-if="currentBaby" class="actionbar ref-actions">
      <NuxtLink class="btn line" to="/baby/edit">修改父母身高</NuxtLink>
      <button type="button" class="btn primary" :class="{ disabled: refreshing }" @click="regenerate">
        {{ refreshing ? '生成中…' : '重新生成参考' }}
      </button>
    </div>
  </div>
</template>

<style lang="scss">
@use '../../assets/styles/pages/height';
</style>
