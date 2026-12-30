<script setup lang="ts">
import type { FavoriteItemDto, RecipeCardDto } from '~/types/api'
import { FALLBACK_RECIPES } from '~/data/fallback'
import { toRecipeCard } from '~/utils/adapters'
import { monthAge } from '~/utils/date'

const FILTERS = [
  { key: 'all', label: '全部' },
  { key: 'm6', label: '6M+' },
  { key: 'm8', label: '8M+' },
  { key: 'm10', label: '10M+' },
  { key: 'm12', label: '12M+' },
  { key: 'finger', label: '手指食物' },
  { key: 'iron', label: '补铁' }
]

const { isAuthed, token } = useAuth()
const { currentBaby } = useSession()

const { data: cardList } = await useAsyncData('food-list', () => loadRecipeCards(50), {
  default: () => FALLBACK_RECIPES as RecipeCardDto[]
})

const recipes = computed(() => (cardList.value || []).map(toRecipeCard))
const months = computed(() => (currentBaby.value ? monthAge(currentBaby.value.birthday) : 8))

const filter = ref('all')
const keyword = ref('')
const favoriteIds = ref<string[]>([])

const list = computed(() => recipes.value.filter(item => {
  if (keyword.value && !item.title.includes(keyword.value)) return false
  if (filter.value === 'm6') return item.monthMin <= 6
  if (filter.value === 'm8') return item.monthMin <= 8
  if (filter.value === 'm10') return item.monthMin <= 10
  if (filter.value === 'm12') return item.monthMin <= 12
  if (filter.value === 'finger') return item.tags.includes('手指食物')
  if (filter.value === 'iron') return item.tags.includes('补铁') || item.tags.includes('高铁')
  return true
}))

const activeLabel = computed(() => FILTERS.find(item => item.key === filter.value)?.label || '全部')
const planRecipes = computed(() => (list.value.length ? list.value : recipes.value).slice(0, 3))

onMounted(async () => {
  if (!isAuthed.value || !token.value) return
  try {
    const items = await apiGet<FavoriteItemDto[]>('/api/v1/favorites?targetType=RECIPE', token.value)
    favoriteIds.value = (items || []).map(item => String(item.targetId))
  } catch (error) {
    favoriteIds.value = []
  }
})

async function toggleFavorite(id: string) {
  if (!isAuthed.value || !token.value) {
    await navigateTo('/login?redirect=/food')
    return
  }
  const saved = favoriteIds.value.includes(id)
  try {
    if (saved) {
      await apiRequest<void>(`/api/v1/favorites?targetType=RECIPE&targetId=${id}`, {
        method: 'DELETE',
        token: token.value
      })
      favoriteIds.value = favoriteIds.value.filter(item => item !== id)
    } else {
      await apiPost<{ favorited: boolean }>('/api/v1/favorites', { targetType: 'RECIPE', targetId: Number(id) }, { token: token.value })
      favoriteIds.value = [...favoriteIds.value, id]
    }
  } catch (error) {
    // 收藏失败不阻断浏览
  }
}

const faqItems = [
  {
    q: '宝宝几个月可以开始添加辅食？',
    a: '多数健康足月儿在满 6 月龄、出现挺舌反射减弱、能扶坐并主动张嘴时开始添加辅食；最早不早于 4 月龄，最晚不建议晚于 8 月龄。早产儿按矫正月龄评估，具体请咨询儿保医生。'
  },
  {
    q: '第一口辅食吃什么？',
    a: '优先选择强化铁的高铁米粉或肉泥，从 1–2 小勺开始，质地由稀糊逐步变稠。每次只添加一种新食材，连续观察 3 天，白天添加便于观察皮疹与排便变化。'
  },
  {
    q: '1 岁内为什么不能加盐、糖和蜂蜜？',
    a: '1 岁内肾脏浓缩能力有限，额外钠会增加负担；糖容易形成偏好并增加龋齿风险；蜂蜜可能含肉毒杆菌芽孢，1 岁内禁止食用。整粒坚果、果冻等噎呛风险食物也应避免。'
  },
  {
    q: '食谱里的月龄是硬性要求吗？',
    a: '食谱月龄是建议起始月龄，用于提示质地与食材形态（糊状、稠泥、颗粒、手指食物）。宝宝的咀嚼能力、过敏史与进食技能差异较大，应以实际进食表现和医生建议为准。'
  }
]

usePageSeo({
  title: '辅食食谱 · 6–24 月龄分月龄做法与食材清单',
  description: '按月龄筛选的婴幼儿辅食食谱：南瓜小米糊、西兰花土豆泥、鳕鱼胡萝卜粥等，含食材克数、分步做法、过敏原标注与添加顺序说明。支持手机浏览，登录后可收藏食谱。',
  keywords: ['辅食食谱', '6个月辅食', '高铁米粉', '宝宝辅食做法', '手指食物', '辅食添加顺序'],
  path: '/food',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'CollectionPage',
      name: '婴幼儿辅食食谱',
      description: '按月龄筛选的婴幼儿辅食食谱与做法，含食材清单、分步步骤与过敏原提示。',
      inLanguage: 'zh-CN'
    },
    {
      '@context': 'https://schema.org',
      '@type': 'FAQPage',
      mainEntity: faqItems.map(item => ({
        '@type': 'Question',
        name: item.q,
        acceptedAnswer: { '@type': 'Answer', text: item.a }
      }))
    }
  ]
})
</script>

<template>
  <div class="page">
    <AppNav title="辅食" align="left">
      <template #right>
        <NuxtLink class="nav-btn" to="/mine" aria-label="我的收藏">
          <BaseIcon name="heart" tone="muted" :size="19" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <nav class="breadcrumb" aria-label="面包屑">
          <NuxtLink to="/">首页</NuxtLink>
          <span>/</span>
          <span>辅食食谱</span>
        </nav>

        <section class="seo-intro">
          <h1>按月龄选辅食，比按食材更容易</h1>
          <p>
            辅食添加的核心变量是月龄与质地：6 月龄以细腻糊状为主，7–8 月龄过渡到稠泥与软颗粒，
            9–12 月龄尝试手指食物。下面的食谱都按建议起始月龄标注，并列出食材克数、步骤与过敏原，
            可直接照着做。
          </p>
          <p class="seo-summary">
            添加顺序结论：先强化铁（米粉、红肉泥），再逐步引入蔬菜、水果与鱼类；
            每次只加一种新食材并观察 3 天；1 岁内不加盐、糖与蜂蜜。
          </p>
        </section>

        <div class="searchbar">
          <BaseIcon name="search" tone="muted" :size="16" />
          <input
            v-model="keyword"
            class="search-input"
            type="search"
            enterkeyhint="search"
            placeholder="搜食谱 / 食材，如 南瓜、鳕鱼"
            aria-label="搜索食谱或食材"
          >
          <button v-if="keyword" type="button" class="nav-btn" aria-label="清空搜索" @click="keyword = ''">
            <BaseIcon name="close" tone="muted" :size="14" />
          </button>
        </div>

        <section class="plan-card" aria-labelledby="plan-title">
          <div class="between">
            <div>
              <h2 id="plan-title" class="h3">本周辅食计划</h2>
              <p class="mini-t plan-sub">按 {{ Math.floor(months) }} 月龄推荐 · 每天 2 餐辅食</p>
            </div>
            <span class="plan-tag">
              <BaseIcon name="calendar" tone="white" :size="13" />
              <span>3 天</span>
            </span>
          </div>
          <div class="plan-days">
            <NuxtLink
              v-for="(item, index) in planRecipes"
              :key="item.id"
              class="day"
              :to="`/food/${item.id}`"
            >
              <span class="d">{{ index === 0 ? '今天' : index === 1 ? '明天' : '后天' }}</span>
              <span class="t">{{ item.title }}</span>
              <span class="s">{{ index === 0 ? '上午' : '下午' }} · {{ item.minutes }} 分钟</span>
            </NuxtLink>
          </div>
          <p class="plan-foot">
            <BaseIcon name="leaf" tone="green" :size="13" />
            <span class="mini-t">新食材一次只加一种，连续观察 3 天</span>
          </p>
        </section>

        <div class="chip-scroll">
          <div class="chip-row" role="tablist" aria-label="按条件筛选食谱">
            <button
              v-for="item in FILTERS"
              :key="item.key"
              type="button"
              class="chip"
              :class="{ on: filter === item.key }"
              role="tab"
              :aria-selected="filter === item.key"
              @click="filter = item.key"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <div class="sec">
          <h2 class="h3">{{ filter === 'all' ? '全部食谱' : activeLabel }}</h2>
          <span class="mini-t muted">{{ list.length }} 个</span>
        </div>

        <div v-if="list.length === 0" class="empty">
          <span class="art"><BaseIcon name="bowl" tone="green" :size="34" /></span>
          <p class="h3">没有找到对应食谱</p>
          <span class="tiny">换个关键词，或看看其他月龄的推荐</span>
        </div>

        <div v-else class="food-list">
          <article v-for="item in list" :key="item.id" class="recipe">
            <NuxtLink class="thumb" :class="`t${item.tone}`" :to="`/food/${item.id}`" :aria-label="`查看食谱 ${item.title}`">
              <BaseIcon name="bowl" tone="green" :size="30" />
              <span v-if="item.video" class="video-flag">
                <BaseIcon name="play" tone="white" :size="9" /><span>视频</span>
              </span>
            </NuxtLink>
            <div class="body">
              <div class="between">
                <h3 class="nm grow">
                  <NuxtLink :to="`/food/${item.id}`">{{ item.title }}</NuxtLink>
                </h3>
                <button type="button" class="fav" :aria-label="favoriteIds.includes(item.id) ? '取消收藏' : '收藏食谱'" @click="toggleFavorite(item.id)">
                  <BaseIcon name="heart" :tone="favoriteIds.includes(item.id) ? 'orange' : 'muted'" :size="17" />
                </button>
              </div>
              <div class="meta">
                <span class="tag green">{{ item.monthMin }}M+</span>
                <span class="tag grey">{{ item.minutes }} 分钟</span>
                <span v-for="tag in item.tags" :key="tag" class="tag orange">{{ tag }}</span>
              </div>
              <p class="foot">
                <BaseIcon name="info" tone="muted" :size="11" />
                <span>{{ item.allergens.length ? `含过敏原：${item.allergens.join('、')}` : '暂无常见过敏原' }}</span>
              </p>
            </div>
          </article>
        </div>

        <FaqBlock :items="faqItems" title="辅食添加常见问题" />

        <p class="disc mt12">
          食谱由合作营养师审核，月龄为建议起始月龄；宝宝个体差异、过敏史请以儿保医生意见为准。
          页面不展示任何疾病治疗或功效宣称。
        </p>

        <SiteFooter />
      </div>
    </main>
  </div>
</template>
