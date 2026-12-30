<script setup lang="ts">
import { FALLBACK_PRODUCTS, FALLBACK_RECIPES } from '~/data/fallback'
import type { ProductCardDto, RecipeCardDto } from '~/types/api'
import { toProduct, toRecipeCard } from '~/utils/adapters'
import { PLATFORM } from '~/utils/constants'
import { ageText, monthAge, shortDate } from '~/utils/date'

const { isAuthed } = useAuth()
const { babies, currentBaby, babyRecords, loading: sessionLoading, ensureLoaded } = useSession()

const { data: content } = await useAsyncData('home-content', async () => ({
  recipes: await loadRecipeCards(50),
  products: await loadProductCards(50)
}), {
  default: () => ({ recipes: FALLBACK_RECIPES as RecipeCardDto[], products: FALLBACK_PRODUCTS as ProductCardDto[] })
})

if (import.meta.server) {
  await ensureLoaded()
} else {
  onMounted(() => { ensureLoaded() })
}

const recipes = computed(() => (content.value?.recipes || []).map(toRecipeCard))
const products = computed(() => (content.value?.products || []).map(toProduct))

const latest = computed(() => babyRecords.value[babyRecords.value.length - 1])
const months = computed(() => (currentBaby.value ? monthAge(currentBaby.value.birthday) : 8))

const suggestedRecipes = computed(() => {
  const limit = Math.max(6, months.value)
  const list = recipes.value.filter(item => item.monthMin <= limit)
  return list.length ? list : recipes.value
})
const topRecipe = computed(() => suggestedRecipes.value[suggestedRecipes.value.length - 1] || recipes.value[0])
const featured = computed(() => products.value.slice(0, 4))

const faqItems = [
  {
    q: '芽芽成长是什么？',
    a: '芽芽成长是面向 0–6 岁家庭的成长记录与母婴好物返利工具：记录身高体重与头围，按 WHO 2006 儿童生长标准估算百分位，提供按月龄筛选的辅食食谱，并整理淘宝、京东、拼多多的母婴好物。'
  },
  {
    q: '百分位是怎么算出来的？',
    a: '以月龄、性别对应的 WHO 2006 儿童生长标准中位数（M）与标准差（SD）做 Z 值换算，再折算成百分位。单次测量受时间、姿势与测量方式影响，更建议观察连续 3 个月以上的趋势。'
  },
  {
    q: '网站在售商品是真的吗？价格以哪个为准？',
    a: '商品来自淘宝联盟、京东联盟与多多进宝的公开推广接口，标价为页面展示价。点「去购买」会先创建一次推广点击记录，再经 302 跳转到联盟商品页，最终价格、库存与售后均以跳转后的平台页面为准。'
  },
  {
    q: '返利什么时候能到账？',
    a: '下单后先显示「预估」，确认收货后进入「待确认」，联盟结算完成后变为「已结算」，此时才计入可提现余额；提现申请审核通过后打入微信零钱。退款与取消订单会导致佣金失效。'
  }
]

usePageSeo({
  title: '婴幼儿成长记录、辅食食谱与母婴好物返利',
  description: '芽芽成长提供 WHO 2006 儿童生长标准百分位解读、0–3 岁分月龄辅食食谱、生长曲线记录，以及淘宝 / 京东 / 拼多多母婴好物返利。支持手机浏览器直接使用，商品链接经站内 302 直达联盟页面。',
  keywords: ['婴幼儿成长记录', '宝宝身高体重标准', '百分位', '辅食食谱', '母婴好物返利', 'WHO 儿童生长标准'],
  path: '/',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'FAQPage',
      mainEntity: faqItems.map(item => ({
        '@type': 'Question',
        name: item.q,
        acceptedAnswer: { '@type': 'Answer', text: item.a }
      }))
    },
    {
      '@context': 'https://schema.org',
      '@type': 'ItemList',
      name: '按本月龄推荐的辅食食谱',
      itemListElement: recipes.value.slice(0, 6).map((item, index) => ({
        '@type': 'ListItem',
        position: index + 1,
        name: item.title,
        url: `/food/${item.id}`
      }))
    }
  ]
})
</script>

<template>
  <div class="page">
    <AppNav align="left">
      <template #left>
        <BaseIcon name="leaf" tone="green" :size="22" />
      </template>
      <template #title>
        <span class="nav-brand">芽芽成长</span>
      </template>
      <template #right>
        <NuxtLink class="nav-btn" to="/standards" aria-label="生长标准参考表">
          <BaseIcon name="bell" tone="ink" :size="19" />
        </NuxtLink>
        <NuxtLink class="nav-btn" to="/mine" aria-label="个人中心">
          <BaseIcon name="gear" tone="ink" :size="19" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <div v-if="!isAuthed" class="login-tip">
          <BaseIcon name="info" tone="green" :size="16" />
          <span class="tiny grow">当前为游客浏览，登录后可同步记录与返利</span>
          <NuxtLink class="tiny green" to="/login">去登录</NuxtLink>
        </div>

        <NuxtLink v-if="currentBaby" class="baby-card" to="/growth" aria-labelledby="hero-name">
          <span class="ava">{{ currentBaby.name.slice(0, 1) }}</span>
          <span class="grow">
            <span id="hero-name" class="baby-name">{{ currentBaby.name }}</span>
            <span class="baby-age">{{ ageText(currentBaby.birthday) }}</span>
          </span>
          <span class="baby-nums">
            <span class="bn">
              <span class="k">身高</span>
              <span class="v">{{ latest?.height ?? '--' }}<span class="u">cm</span></span>
            </span>
            <span class="bn">
              <span class="k">体重</span>
              <span class="v">{{ latest?.weight ?? '--' }}<span class="u">kg</span></span>
            </span>
          </span>
        </NuxtLink>

        <section v-else class="card" aria-labelledby="guest-title">
          <h2 id="guest-title" class="h3">{{ sessionLoading && isAuthed ? '正在同步宝宝档案…' : '还没有宝宝档案' }}</h2>
          <p class="tiny sub mt6">
            登录后创建宝宝档案（小名、性别、出生日期），即可记录身高体重、查看百分位与成长曲线。
            宝宝信息属于儿童个人信息，仅用于曲线与内容推荐，可随时导出或删除。
          </p>
          <NuxtLink class="btn primary block mt10" to="/login">
            登录并创建档案
          </NuxtLink>
        </section>

        <div class="quick-grid cols5">
          <NuxtLink class="q" :to="isAuthed ? '/growth/record' : '/login?redirect=/growth/record'">
            <span class="ic"><BaseIcon name="edit" tone="green" :size="19" /></span>
            <span>成长记录</span>
          </NuxtLink>
          <NuxtLink class="q" :to="isAuthed ? '/growth/height' : '/login?redirect=/growth/height'">
            <span class="ic warm"><BaseIcon name="trophy" tone="orange" :size="19" /></span>
            <span>身高参考</span>
          </NuxtLink>
          <NuxtLink class="q" to="/food">
            <span class="ic"><BaseIcon name="bowl" tone="green" :size="19" /></span>
            <span>辅食食谱</span>
          </NuxtLink>
          <NuxtLink class="q" to="/shop">
            <span class="ic warm"><BaseIcon name="bag" tone="orange" :size="19" /></span>
            <span>好物推荐</span>
          </NuxtLink>
          <NuxtLink class="q" to="/food">
            <span class="ic"><BaseIcon name="play" tone="green" :size="19" /></span>
            <span>视频教程</span>
          </NuxtLink>
        </div>

        <section class="card today-card" aria-label="今日数据">
          <div class="between today-head">
            <h2 class="h3">今日数据</h2>
            <span class="mini-t muted">{{ latest ? `${shortDate(latest.date)} 录入` : '暂无记录' }}</span>
          </div>
          <div class="today-grid">
            <div class="tm">
              <span class="k">身高</span>
              <span class="v">{{ latest?.height ?? '--' }}<span class="u">cm</span></span>
            </div>
            <div class="tm">
              <span class="k">体重</span>
              <span class="v">{{ latest?.weight ?? '--' }}<span class="u">kg</span></span>
            </div>
            <div class="tm">
              <span class="k">头围</span>
              <span class="v">{{ latest?.head ?? '--' }}<span class="u">cm</span></span>
            </div>
          </div>
        </section>

        <template v-if="topRecipe">
          <div class="sec">
            <h2 class="h3">{{ Math.max(6, Math.floor(months)) }} 月辅食推荐</h2>
            <NuxtLink class="more" to="/food">
              <span>更多</span>
              <BaseIcon name="chev" tone="muted" :size="13" />
            </NuxtLink>
          </div>

          <NuxtLink class="recipe" :to="`/food/${topRecipe.id}`">
            <span class="thumb" :class="`t${topRecipe.tone}`">
              <BaseIcon name="bowl" tone="green" :size="30" />
              <span v-if="topRecipe.video" class="video-flag">
                <BaseIcon name="play" tone="white" :size="9" /><span>视频</span>
              </span>
            </span>
            <span class="body">
              <span class="nm">{{ topRecipe.title }}</span>
              <span class="recipe-desc tiny muted clamp2">{{ topRecipe.intro }}</span>
              <span class="foot">
                <span class="tag green">{{ topRecipe.monthMin }}M+</span>
                <span>{{ topRecipe.minutes }} 分钟</span>
                <span class="go">
                  <span>查看</span>
                  <BaseIcon name="chev" tone="green" :size="11" />
                </span>
              </span>
            </span>
          </NuxtLink>
        </template>

        <div class="sec">
          <h2 class="h3">精选好物</h2>
          <NuxtLink class="more" to="/shop">
            <span>更多</span>
            <BaseIcon name="chev" tone="muted" :size="13" />
          </NuxtLink>
        </div>

        <div class="shop-list">
          <NuxtLink v-for="item in featured" :key="item.id" class="prod" :to="`/shop/${item.id}`">
            <span class="thumb" :class="`t${item.tone}`">
              <BaseIcon name="bag" tone="green" :size="32" />
            </span>
            <span class="grow prod-body">
              <span class="nm">{{ item.title }}</span>
              <span class="row gap6 mt4">
                <span :class="PLATFORM[item.platform].className">{{ PLATFORM[item.platform].label }}</span>
                <span class="mini-t muted">{{ item.shop }}</span>
              </span>
              <span class="tags">
                <span v-for="tag in item.tags" :key="tag" class="tag grey">{{ tag }}</span>
              </span>
              <span class="price">
                <span class="now"><small>¥</small>{{ item.price }}</span>
                <span class="was">¥{{ item.originPrice }}</span>
                <span class="rebate">预估返 ¥{{ (item.price * item.commissionRate / 100).toFixed(2) }}</span>
              </span>
              <span class="mini-t muted sales">{{ item.sales }}</span>
            </span>
          </NuxtLink>
        </div>

        <section class="seo-intro">
          <h1>记录生长曲线，选对每一口辅食</h1>
          <p>
            芽芽成长把三件事放在一个页面里：按月龄记录身高、体重与头围并绘制成长曲线；
            用 WHO 2006 儿童生长标准估算百分位，判断宝宝在同龄人中的相对位置；
            再按当前月龄推荐高铁、易消化的辅食食谱，并整理淘宝、京东、拼多多的母婴好物。
          </p>
          <p>
            所有工具都可以直接在手机浏览器使用，无需安装小程序。成长记录不上公开展示，仅用于曲线与内容推荐；
            商品链接为联盟推广链接，成交后我们可能获得佣金，不影响你的成交价格。
          </p>
          <div class="seo-meta">
            <span class="tag green">WHO 2006 标准</span>
            <span class="tag grey">0–6 岁</span>
            <span class="tag grey">分月龄辅食</span>
            <span class="tag orange">返利最高 12%</span>
          </div>
          <p class="seo-summary">
            结论：想判断宝宝身高是否正常，先按「月龄 + 性别 + 卧位/立位」查百分位，再看连续 3 个月的曲线趋势；
            单次 P 值只说明相对位置，不构成健康结论。
          </p>
          <NuxtLink class="pct-card mt10" to="/standards">
            <span class="grow">
              <span class="row gap6">
                <BaseIcon name="trophy" tone="gold" :size="16" />
                <span class="h3">0–24 月龄生长标准参考表</span>
              </span>
              <span class="tiny muted mt4">P3 / P50 / P97 身长参考值，含查看方法与常见问题</span>
            </span>
            <BaseIcon name="chev" tone="muted" :size="14" />
          </NuxtLink>
        </section>

        <FaqBlock :items="faqItems" title="关于芽芽成长" />

        <p class="disclosure">
          成长数据仅用于曲线与内容推荐，不用于广告定向；商品链接为推广链接，成交后我们可能获得佣金。
        </p>

        <SiteFooter />
      </div>
    </main>
  </div>
</template>