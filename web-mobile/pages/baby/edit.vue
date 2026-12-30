<script setup lang="ts">
import type { BabyDto } from '~/types/api'
import { dotDate, today } from '~/utils/date'

const { token } = useAuth()
const { currentBaby, loading, ensureLoaded } = useSession()

const name = ref('')
const gender = ref<'boy' | 'girl'>('girl')
const birthday = ref(today())
const birthHeight = ref('')
const birthWeight = ref('')
const fatherHeight = ref('')
const motherHeight = ref('')
const relation = ref('妈妈')
const submitting = ref(false)
const errorText = ref('')

onMounted(async () => {
  await ensureLoaded()
  const baby = currentBaby.value
  if (!baby) return
  name.value = baby.name
  gender.value = baby.gender
  birthday.value = baby.birthday
  birthHeight.value = baby.birthHeight ? String(baby.birthHeight) : ''
  birthWeight.value = baby.birthWeight ? String(baby.birthWeight) : ''
  fatherHeight.value = baby.fatherHeight ? String(baby.fatherHeight) : ''
  motherHeight.value = baby.motherHeight ? String(baby.motherHeight) : ''
  relation.value = baby.relation
})

async function save() {
  if (!token.value) {
    await navigateTo('/login?redirect=/baby/edit')
    return
  }
  if (!name.value.trim()) {
    errorText.value = '请填写宝宝小名'
    return
  }
  if (birthday.value > today()) {
    errorText.value = '生日不能晚于今天'
    return
  }
  const father = fatherHeight.value ? Number(fatherHeight.value) : null
  const mother = motherHeight.value ? Number(motherHeight.value) : null
  if (father != null && (!Number.isFinite(father) || father < 120 || father > 220)) {
    errorText.value = '父亲身高应在 120–220cm'
    return
  }
  if (mother != null && (!Number.isFinite(mother) || mother < 120 || mother > 220)) {
    errorText.value = '母亲身高应在 120–220cm'
    return
  }
  submitting.value = true
  errorText.value = ''
  const payload = {
    nickname: name.value.trim(),
    gender: gender.value === 'boy' ? 'BOY' : 'GIRL',
    birthday: birthday.value,
    birthHeightCm: birthHeight.value ? Number(birthHeight.value) : undefined,
    birthWeightKg: birthWeight.value ? Number(birthWeight.value) : undefined,
    fatherHeightCm: father,
    motherHeightCm: mother,
    relation: relation.value
  }
  try {
    if (currentBaby.value) {
      await apiRequest<BabyDto>(`/api/v1/babies/${currentBaby.value.id}`, {
        method: 'PATCH',
        body: payload,
        token: token.value
      })
    } else {
      await apiPost<BabyDto>('/api/v1/babies', payload, { token: token.value })
    }
    await ensureLoaded(true)
    await navigateTo('/growth')
  } catch (error) {
    errorText.value = (error as Error).message || '保存失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}

usePageSeo({
  title: '宝宝档案 · 出生信息与生长标准',
  description: '填写宝宝小名、性别、出生日期与出生身长体重，可选填父母身高用于遗传靶身高参考。',
  path: '/baby/edit',
  noindex: true
})
</script>

<template>
  <div class="page">
    <AppNav title="宝宝档案" back />

    <main id="main" class="page-scroll">
      <div class="scroll-inner">
        <h1 class="sr-only">宝宝档案</h1>
        <div v-if="loading && !currentBaby" class="empty">
          <p class="h3">正在同步档案…</p>
        </div>

        <template v-else>
          <div class="avatar-block">
            <span class="ava xl" :class="{ orange: gender === 'boy' }">{{ name.slice(0, 1) || '宝' }}</span>
            <p class="mini-t muted mt8">头像使用小名首字，正式版本可上传照片</p>
          </div>

          <div class="card form-card">
            <label class="field">
              <span class="k">宝宝小名 <span class="req">*</span></span>
              <span class="v">
                <input v-model="name" class="input name-input" type="text" maxlength="10" placeholder="如 小满" autocomplete="off">
              </span>
            </label>

            <div class="field">
              <span class="k">性别</span>
              <span class="v">
                <span class="seg gender">
                  <button type="button" class="s" :class="{ on: gender === 'girl' }" @click="gender = 'girl'">女宝</button>
                  <button type="button" class="s" :class="{ on: gender === 'boy' }" @click="gender = 'boy'">男宝</button>
                </span>
              </span>
            </div>

            <label class="field">
              <span class="k">出生日期 <span class="req">*</span></span>
              <span class="v">
                <input v-model="birthday" class="input" type="date" :max="today()">
                <BaseIcon name="calendar" tone="muted" :size="15" />
              </span>
            </label>

            <label class="field">
              <span class="k">出生身长</span>
              <span class="v">
                <input v-model="birthHeight" class="input" type="text" inputmode="decimal" placeholder="选填" autocomplete="off">
                <span class="unit">cm</span>
              </span>
            </label>

            <label class="field">
              <span class="k">出生体重</span>
              <span class="v">
                <input v-model="birthWeight" class="input" type="text" inputmode="decimal" placeholder="选填" autocomplete="off">
                <span class="unit">kg</span>
              </span>
            </label>

            <div class="field">
              <span class="k">我是宝宝的</span>
              <span class="v">
                <span class="seg relation">
                  <button
                    v-for="item in ['妈妈', '爸爸', '其他']"
                    :key="item"
                    type="button"
                    class="s"
                    :class="{ on: relation === item }"
                    @click="relation = item"
                  >
                    {{ item }}
                  </button>
                </span>
              </span>
            </div>
          </div>

          <p class="label">父母身高（用于身高参考）</p>
          <div class="card form-card">
            <label class="field">
              <span class="k">父亲身高</span>
              <span class="v">
                <input v-model="fatherHeight" class="input" type="text" inputmode="decimal" placeholder="选填，120–220" autocomplete="off">
                <span class="unit">cm</span>
              </span>
            </label>

            <label class="field">
              <span class="k">母亲身高</span>
              <span class="v">
                <input v-model="motherHeight" class="input" type="text" inputmode="decimal" placeholder="选填，120–220" autocomplete="off">
                <span class="unit">cm</span>
              </span>
            </label>
          </div>
          <p class="helper">仅用于遗传靶身高参考，可随时修改或清空。</p>

          <p v-if="errorText" class="alert danger mt12" role="alert">
            <BaseIcon name="shield" tone="muted" :size="14" />
            <span>{{ errorText }}</span>
          </p>

          <div class="alert info mt12">
            <BaseIcon name="shield" tone="green" :size="14" />
            <span>
              宝宝信息属于儿童个人信息，仅用于生长曲线、月龄内容推荐；创建前需监护人同意，可随时导出或删除。
            </span>
          </div>

          <p class="disc mt12">
            性别与出生日期决定使用的生长标准（男童 / 女童），修改后历史记录的百分位会按新标准重新计算。
          </p>

          <div class="row gap10 mt12">
            <NuxtLink class="btn ghost grow" to="/standards">查看生长标准</NuxtLink>
            <NuxtLink v-if="currentBaby" class="btn ghost grow" to="/growth">返回成长</NuxtLink>
            <span v-else class="mini-t muted">当前日期 {{ dotDate(today()) }}</span>
          </div>
        </template>
      </div>
    </main>

    <div class="actionbar">
      <button type="button" class="btn primary block" :class="{ disabled: submitting }" @click="save">
        {{ submitting ? '保存中…' : '保存档案' }}
      </button>
    </div>
  </div>
</template>
