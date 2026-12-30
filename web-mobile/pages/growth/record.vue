<script setup lang="ts">
import { today } from '~/utils/date'

const { token } = useAuth()
const { currentBaby, loading, ensureLoaded } = useSession()

const date = ref(today())
const height = ref('')
const weight = ref('')
const head = ref('')
const measure = ref<'lying' | 'standing'>('lying')
const note = ref('')
const submitting = ref(false)
const errorText = ref('')

onMounted(() => { ensureLoaded() })

const canSubmit = computed(() => !submitting.value && !!height.value)

async function save() {
  const h = Number(height.value)
  if (!height.value || Number.isNaN(h) || h < 20 || h > 120) {
    errorText.value = '请填写有效身高（20–120cm）'
    return
  }
  if (weight.value && (Number(weight.value) < 1 || Number(weight.value) > 40)) {
    errorText.value = '请检查体重范围（1–40kg）'
    return
  }
  if (date.value > today()) {
    errorText.value = '测量日期不能晚于今天'
    return
  }
  if (!currentBaby.value || !token.value) {
    errorText.value = '请先创建宝宝档案'
    return
  }

  submitting.value = true
  errorText.value = ''
  try {
    await apiPost(
      `/api/v1/babies/${currentBaby.value.id}/growth-records`,
      {
        measuredAt: date.value,
        measurementType: measure.value === 'lying' ? 'LYING_LENGTH' : 'STANDING_HEIGHT',
        heightCm: h,
        weightKg: weight.value ? Number(weight.value) : undefined,
        headCircumferenceCm: head.value ? Number(head.value) : undefined,
        remark: note.value || undefined
      },
      { token: token.value }
    )
    await ensureLoaded(true)
    await navigateTo('/growth')
  } catch (error) {
    errorText.value = (error as Error).message || '保存失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

usePageSeo({
  title: '记录身高体重',
  description: '记录宝宝的身长、体重、头围与测量方式，保存后自动生成成长曲线与百分位。',
  path: '/growth/record',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="记录身高体重" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner">
        <h1 class="sr-only">记录身高体重</h1>
        <div v-if="!currentBaby" class="empty">
          <span class="art"><BaseIcon name="user" tone="green" :size="32" /></span>
          <p class="h3">{{ loading ? '正在同步档案…' : '还没有宝宝档案' }}</p>
          <span class="tiny">先创建宝宝档案，才能记录成长数据</span>
          <NuxtLink class="btn primary mt12" to="/baby/edit">创建宝宝档案</NuxtLink>
        </div>

        <template v-else>
          <div class="card form-card">
            <label class="field">
              <span class="k">测量日期</span>
              <span class="v">
                <input v-model="date" class="input" type="date" :max="today()">
                <BaseIcon name="calendar" tone="muted" :size="15" />
              </span>
            </label>

            <label class="field">
              <span class="k">身长 / 身高 <span class="req">*</span></span>
              <span class="v">
                <input v-model="height" class="input" type="text" inputmode="decimal" placeholder="0.0" autocomplete="off">
                <span class="unit">cm</span>
              </span>
            </label>

            <label class="field">
              <span class="k">体重</span>
              <span class="v">
                <input v-model="weight" class="input" type="text" inputmode="decimal" placeholder="0.00" autocomplete="off">
                <span class="unit">kg</span>
              </span>
            </label>

            <label class="field">
              <span class="k">头围</span>
              <span class="v">
                <input v-model="head" class="input" type="text" inputmode="decimal" placeholder="选填" autocomplete="off">
                <span class="unit">cm</span>
              </span>
            </label>
          </div>

          <p class="label">测量方式</p>
          <div class="card form-card">
            <div class="seg" role="tablist" aria-label="测量方式">
              <button type="button" class="s" :class="{ on: measure === 'lying' }" role="tab" :aria-selected="measure === 'lying'" @click="measure = 'lying'">卧位身长</button>
              <button type="button" class="s" :class="{ on: measure === 'standing' }" role="tab" :aria-selected="measure === 'standing'" @click="measure = 'standing'">立位身高</button>
            </div>
            <p class="helper">2 岁前建议卧位测量；保存后会按宝宝月龄自动选择标准版本。</p>
          </div>

          <p class="label">备注</p>
          <div class="card form-card">
            <textarea v-model="note" class="textarea" rows="3" maxlength="120" placeholder="例如：社区体检、餐前测量、最近感冒" />
            <span class="mini-t muted mt4">共 {{ note.length }}/120 字</span>
          </div>

          <div class="alert warn mt12">
            <BaseIcon name="info" tone="orange" :size="14" />
            <span>
              测量方式会影响标准比对：卧位身长通常比立位身高多 0.7cm 左右。请尽量保持同一时间、同一方式测量。
            </span>
          </div>

          <p v-if="errorText" class="alert danger mt12" role="alert">
            <BaseIcon name="shield" tone="muted" :size="14" />
            <span>{{ errorText }}</span>
          </p>

          <p class="disc mt12">
            记录仅用于生成成长曲线与内容推荐，不会公开展示；协作者记录会标注来源，可在家庭成员页随时撤销权限。
          </p>
        </template>
      </div>
    </main>

    <div class="actionbar">
      <button type="button" class="btn primary block" :class="{ disabled: !canSubmit }" @click="save">
        {{ submitting ? '保存中…' : '保存记录' }}
      </button>
    </div>
  </div>
</template>
