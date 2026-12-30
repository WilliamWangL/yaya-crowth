<script setup lang="ts">
const route = useRoute()
const { login } = useAuth()

const phone = ref('')
const nickname = ref('')
const agreed = ref(false)
const loading = ref(false)
const errorText = ref('')

const redirect = computed(() => {
  const target = String(route.query.redirect || '')
  return target.startsWith('/') && !target.startsWith('//') ? target : '/'
})

async function handleLogin() {
  if (!agreed.value) {
    errorText.value = '请先阅读并同意协议'
    return
  }
  if (loading.value) return
  if (phone.value && !/^1\d{10}$/.test(phone.value)) {
    errorText.value = '手机号格式不正确，可留空直接体验'
    return
  }
  loading.value = true
  errorText.value = ''
  try {
    await login(phone.value || undefined, nickname.value || undefined)
    await navigateTo(redirect.value)
  } catch (error) {
    errorText.value = (error as Error).message || '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

usePageSeo({
  title: '登录 · 同步成长记录与返利',
  description: '登录芽芽成长后可同步宝宝档案、成长记录、收藏与返利余额。演示环境支持手机号直接登录，未同意协议前不采集任何宝宝信息。',
  path: '/login',
  noindex: true
})
</script>

<template>
  <div class="login">
    <div class="login-brand">
      <span class="logo-lg">芽</span>
      <h1 class="ln">芽芽成长</h1>
      <p class="ls">记录每一天，陪他慢慢长大</p>
    </div>

    <div class="login-art" aria-hidden="true">
      <span class="art-ring" />
      <span class="art-core"><span class="art-char">芽</span></span>
      <span class="art-chip c1">
        <BaseIcon name="growth" tone="green" :size="14" /><span>身高曲线</span>
      </span>
      <span class="art-chip c2">
        <BaseIcon name="bowl" tone="orange" :size="14" /><span>今日辅食</span>
      </span>
      <span class="art-chip c3">
        <BaseIcon name="shield" tone="green" :size="14" /><span>隐私保护</span>
      </span>
    </div>

    <div class="login-cta">
      <label class="login-field">
        <span class="k">手机号（选填，演示环境）</span>
        <input
          v-model="phone"
          class="input"
          type="tel"
          inputmode="numeric"
          maxlength="11"
          autocomplete="tel"
          placeholder="留空即使用演示账号"
        >
      </label>

      <label class="login-field">
        <span class="k">昵称（选填）</span>
        <input
          v-model="nickname"
          class="input"
          type="text"
          maxlength="16"
          placeholder="如 小满妈妈"
        >
      </label>

      <button type="button" class="btn primary block" :class="{ disabled: loading }" @click="handleLogin">
        {{ loading ? '登录中…' : '手机号登录' }}
      </button>

      <NuxtLink class="btn plain block mt8" to="/">先随便看看</NuxtLink>

      <p v-if="errorText" class="login-error" role="alert">{{ errorText }}</p>

      <div class="agree">
        <button type="button" class="check" :class="{ on: agreed }" aria-label="同意协议" :aria-pressed="agreed" @click="agreed = !agreed">
          <BaseIcon v-if="agreed" name="check" tone="white" :size="11" />
        </button>
        <span class="tiny">
          我已阅读并同意
          <NuxtLink class="link" to="/standards">《用户协议》</NuxtLink>
          <NuxtLink class="link" to="/standards">《隐私政策》</NuxtLink>
          <NuxtLink class="link" to="/standards">《儿童个人信息保护规则》</NuxtLink>
          ，登录后将为你创建宝宝档案并同步记录。
        </span>
      </div>

      <p class="disc mt10">
        未同意前不会采集宝宝信息；宝宝档案仅用于生长曲线与辅食推荐，
        可随时在「我的 - 隐私与数据」中导出或删除。演示环境不发送短信、不校验验证码。
      </p>
    </div>
  </div>
</template>
