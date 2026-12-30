<script setup lang="ts">
import type { FavoriteItemDto } from '~/types/api'
import { toRecipeDetail } from '~/utils/adapters'

const route = useRoute()
const id = Number(route.params.id)

if (!Number.isFinite(id)) {
  throw createError({ statusCode: 404, statusMessage: '食谱不存在' })
}

const { data: dto } = await useAsyncData(`food-detail-${id}`, () => loadRecipeDetail(id))

if (!dto.value) {
  throw createError({ statusCode: 404, statusMessage: '食谱不存在' })
}

const recipe = computed(() => toRecipeDetail(dto.value!))
const { isAuthed, token } = useAuth()
const saved = ref(false)
const addedToDiary = ref(false)

onMounted(async () => {
  if (!isAuthed.value || !token.value) return
  try {
    const items = await apiGet<FavoriteItemDto[]>('/api/v1/favorites?targetType=RECIPE', token.value)
    saved.value = (items || []).some(item => String(item.targetId) === String(id))
  } catch (error) {
    saved.value = false
  }
})

async function toggleFavorite() {
  if (!isAuthed.value || !token.value) {
    await navigateTo(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
    return
  }
  try {
    if (saved.value) {
      await apiRequest<void>(`/api/v1/favorites?targetType=RECIPE&targetId=${id}`, { method: 'DELETE', token: token.value })
      saved.value = false
    } else {
      await apiPost<{ favorited: boolean }>('/api/v1/favorites', { targetType: 'RECIPE', targetId: id }, { token: token.value })
      saved.value = true
    }
  } catch (error) {
    saved.value = saved.value
  }
}

function addToDiary() {
  addedToDiary.value = true
}

const isoDuration = computed(() => `PT${recipe.value.minutes}M`)

usePageSeo({
  title: `${recipe.value.title} · ${recipe.value.monthMin} 月龄辅食做法`,
  description: `${recipe.value.summary || recipe.value.intro} 食材：${recipe.value.ingredients.map(item => `${item.name}${item.amount}`).join('、')}。共 ${recipe.value.steps.length} 步，约 ${recipe.value.minutes} 分钟完成。`,
  keywords: [recipe.value.title, `${recipe.value.monthMin}个月辅食`, ...recipe.value.tags],
  path: `/food/${id}`,
  type: 'article',
  publishedAt: '2026-10-28T09:00:00+08:00',
  modifiedAt: '2026-11-20T09:00:00+08:00',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'Recipe',
      name: recipe.value.title,
      description: recipe.value.summary || recipe.value.intro,
      inLanguage: 'zh-CN',
      recipeCategory: '婴幼儿辅食',
      recipeCuisine: '中式',
      recipeYield: '1 人份',
      totalTime: isoDuration.value,
      suitableForDiet: 'https://schema.org/LowSaltDiet',
      keywords: [recipe.value.title, `${recipe.value.monthMin}月龄`, ...recipe.value.tags].join(','),
      recipeIngredient: recipe.value.ingredients.map(item => `${item.name} ${item.amount}`),
      recipeInstructions: recipe.value.steps.map((content, index) => ({
        '@type': 'HowToStep',
        position: index + 1,
        text: content
      })),
      author: { '@type': 'Organization', name: '芽芽成长' },
      datePublished: '2026-10-28',
      dateModified: '2026-11-20'
    },
    {
      '@context': 'https://schema.org',
      '@type': 'BreadcrumbList',
      itemListElement: [
        { '@type': 'ListItem', position: 1, name: '首页', item: '/' },
        { '@type': 'ListItem', position: 2, name: '辅食食谱', item: '/food' },
        { '@type': 'ListItem', position: 3, name: recipe.value.title, item: `/food/${id}` }
      ]
    }
  ]
})
</script>

<template>
  <div class="page">
    <AppNav title="食谱详情" back>
      <template #right>
        <NuxtLink class="nav-btn" to="/food" aria-label="返回食谱列表">
          <BaseIcon name="grid" tone="muted" :size="18" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="detail">
        <div class="hero-thumb" :class="`t${recipe.tone}`">
          <BaseIcon name="bowl" tone="green" :size="62" />
          <span class="hero-badge">{{ recipe.monthMin }}M+ 适用</span>
        </div>

        <div class="detail-body">
          <nav class="breadcrumb" aria-label="面包屑">
            <NuxtLink to="/">首页</NuxtLink>
            <span>/</span>
            <NuxtLink to="/food">辅食食谱</NuxtLink>
            <span>/</span>
            <span>{{ recipe.title }}</span>
          </nav>

          <h1 class="h1">{{ recipe.title }}</h1>
          <div class="row gap6 mt8">
            <span class="tag green">{{ recipe.monthMin }} 月龄起</span>
            <span class="tag grey">{{ recipe.minutes }} 分钟</span>
            <span v-for="tag in recipe.tags" :key="tag" class="tag orange">{{ tag }}</span>
          </div>
          <p class="intro tiny sub">{{ recipe.intro }}</p>

          <section class="sec">
            <h2 class="h3">食材清单</h2>
            <span class="mini-t muted">1 人份</span>
          </section>
          <div class="card ing-card">
            <div v-for="item in recipe.ingredients" :key="item.name" class="ing">
              <span class="dot" />
              <span class="nm">{{ item.name }}</span>
              <span class="amt">{{ item.amount }}</span>
            </div>
          </div>

          <section class="sec">
            <h2 class="h3">做法</h2>
            <span class="mini-t muted">{{ recipe.steps.length }} 步</span>
          </section>
          <ol class="card step-card">
            <li v-for="(step, index) in recipe.steps" :key="index" class="step">
              <span class="idx">{{ index + 1 }}</span>
              <span class="txt">{{ step }}</span>
            </li>
          </ol>

          <section v-if="recipe.tip" class="tip-card">
            <div class="row gap6">
              <BaseIcon name="leaf" tone="green" :size="14" />
              <h2 class="tiny green">小贴士</h2>
            </div>
            <p class="tiny sub mt6">{{ recipe.tip }}</p>
          </section>

          <div v-if="recipe.allergens.length" class="alert warn mt12">
            <BaseIcon name="info" tone="orange" :size="14" />
            <p>
              含常见过敏原：{{ recipe.allergens.join('、') }}。首次添加请少量尝试，并在白天观察 3 天，
              出现皮疹、呕吐、腹泻等情况立即停止并就医。
            </p>
          </div>
          <div v-else class="alert info mt12">
            <BaseIcon name="leaf" tone="green" :size="14" />
            <p>本食谱不含常见过敏原，但仍需确认宝宝已单独尝试过每一种食材。</p>
          </div>

          <div class="review-row">
            <span class="ava sm">营</span>
            <div class="grow">
              <p class="tiny">营养师审核 · 2026-10-28</p>
              <p class="mini-t muted">审核要点：月龄适配、过敏原标注、无功效宣称</p>
            </div>
            <span class="tag green">已审核</span>
          </div>

          <p class="disc mt12">
            食谱为辅食制作参考，不替代医疗建议；1 岁内不加盐、糖与蜂蜜，整粒坚果、果冻等噎呛风险食物请避免。
          </p>

          <nav class="row gap10 mt12" aria-label="相关页面">
            <NuxtLink class="btn xs line" to="/standards">生长标准参考</NuxtLink>
            <NuxtLink class="btn xs line" to="/shop">母婴好物</NuxtLink>
          </nav>

          <SiteFooter />
        </div>
      </div>
    </main>

    <div class="actionbar">
      <button type="button" class="icon-col" @click="toggleFavorite">
        <BaseIcon name="heart" :tone="saved ? 'orange' : 'muted'" :size="20" />
        <span>{{ saved ? '已收藏' : '收藏' }}</span>
      </button>
      <button type="button" class="btn primary grow" @click="addToDiary">
        {{ addedToDiary ? '已加入今日辅食日记' : '加入今日辅食日记' }}
      </button>
    </div>
  </div>
</template>
