<script setup lang="ts">
import type { PromotionDto } from '~/types/api'
import { toProduct } from '~/utils/adapters'
import { PLATFORM } from '~/utils/constants'

const route = useRoute()
const id = Number(route.params.id)

if (!Number.isFinite(id)) {
  throw createError({ statusCode: 404, statusMessage: '商品不存在' })
}

const { data: dto } = await useAsyncData(`shop-detail-${id}`, () => loadProductDetail(id))

if (!dto.value) {
  throw createError({ statusCode: 404, statusMessage: '商品不存在' })
}

const product = computed(() => toProduct(dto.value!))
const platform = computed(() => PLATFORM[product.value.platform])
const rebate = computed(() => product.value.price * product.value.commissionRate / 100)

const { isAuthed, token } = useAuth()
const buying = ref(false)
const saved = ref(false)
const jumpError = ref('')

onMounted(async () => {
  if (!isAuthed.value || !token.value) return
  try {
    const items = await apiGet<{ favoriteId: number, targetId: number }[]>('/api/v1/favorites?targetType=PRODUCT', token.value)
    saved.value = (items || []).some(item => String(item.targetId) === String(id))
  } catch (error) {
    saved.value = false
  }
})

const LADDER = [
  { key: 'ESTIMATED', label: '预估', desc: '下单未付款' },
  { key: 'PENDING', label: '待确认', desc: '已付款待收货' },
  { key: 'SETTLED', label: '已结算', desc: '进入可提现' }
]

async function toggleFavorite() {
  if (!isAuthed.value || !token.value) {
    await navigateTo(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
    return
  }
  try {
    if (saved.value) {
      await apiRequest<void>(`/api/v1/favorites?targetType=PRODUCT&targetId=${id}`, { method: 'DELETE', token: token.value })
      saved.value = false
    } else {
      await apiPost<{ favorited: boolean }>('/api/v1/favorites', { targetType: 'PRODUCT', targetId: id }, { token: token.value })
      saved.value = true
    }
  } catch (error) {
    // 收藏失败不阻断购买流程
  }
}

/**
 * Web 端核心链路：创建推广点击 → 拿到站内 302 中转地址 → 直接跳转。
 * 不再弹确认层、不复制链接，也不依赖小程序跳转能力。
 */
async function buy() {
  if (buying.value) return
  if (!isAuthed.value || !token.value) {
    await navigateTo(`/login?redirect=${encodeURIComponent(route.fullPath)}`)
    return
  }
  buying.value = true
  jumpError.value = ''
  try {
    const promotion = await apiPost<PromotionDto>(
      `/api/v1/products/${id}/promotion-click`,
      { source: 'WEB', scene: 'DETAIL', clientRequestId: `web-${Date.now()}` },
      { token: token.value }
    )
    if (promotion.status !== 'READY' || !promotion.jumpUrl) {
      jumpError.value = '推广链接生成失败，请稍后重试'
      return
    }
    window.location.href = promotion.jumpUrl
  } catch (error) {
    jumpError.value = (error as Error).message || '跳转失败，请稍后重试'
  } finally {
    buying.value = false
  }
}

usePageSeo({
  title: `${product.value.title} · ${platform.value.label}好物`,
  description: `${product.value.title}，${platform.value.fullName}页面价 ¥${product.value.price}，原价 ¥${product.value.originPrice}，佣金比例 ${product.value.commissionRate}%，预估返利 ¥${rebate.value.toFixed(2)}。点击购买经站内 302 直达联盟商品页。`,
  keywords: [product.value.title, product.value.category || '母婴好物', `${platform.value.label}返利`],
  path: `/shop/${id}`,
  type: 'article',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'Product',
      name: product.value.title,
      description: `${product.value.title}，来自${platform.value.fullName}，${product.value.shop}。`,
      category: product.value.category || '母婴用品',
      brand: { '@type': 'Brand', name: product.value.shop },
      offers: {
        '@type': 'Offer',
        price: product.value.price.toFixed(2),
        priceCurrency: 'CNY',
        availability: 'https://schema.org/InStock',
        url: `/shop/${id}`,
        seller: { '@type': 'Organization', name: platform.value.fullName }
      }
    },
    {
      '@context': 'https://schema.org',
      '@type': 'BreadcrumbList',
      itemListElement: [
        { '@type': 'ListItem', position: 1, name: '首页', item: '/' },
        { '@type': 'ListItem', position: 2, name: '母婴好物', item: '/shop' },
        { '@type': 'ListItem', position: 3, name: product.value.title, item: `/shop/${id}` }
      ]
    }
  ]
})
</script>

<template>
  <div class="page">
    <AppNav title="商品详情" back>
      <template #right>
        <NuxtLink class="nav-btn" to="/shop" aria-label="返回好物列表">
          <BaseIcon name="grid" tone="muted" :size="18" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="prod-hero" :class="`t${product.tone}`">
        <BaseIcon name="bag" tone="green" :size="72" />
        <span class="pf-float">
          <span :class="platform.className">{{ platform.label }}</span>
        </span>
      </div>

      <div class="prod-detail">
        <nav class="breadcrumb" aria-label="面包屑">
          <NuxtLink to="/">首页</NuxtLink>
          <span>/</span>
          <NuxtLink to="/shop">母婴好物</NuxtLink>
          <span>/</span>
          <span>{{ product.title }}</span>
        </nav>

        <div class="price-row">
          <span class="now"><small>¥</small>{{ product.price }}</span>
          <span class="was">¥{{ product.originPrice }}</span>
          <span class="rebate">预估返 ¥{{ rebate.toFixed(2) }}</span>
        </div>
        <h1 class="h2 mt8">{{ product.title }}</h1>
        <div class="row gap6 mt6">
          <span class="mini-t muted">{{ product.shop }}</span>
          <span class="dot-sep" />
          <span class="mini-t muted">{{ product.sales }}</span>
        </div>
        <div class="tags mt8">
          <span v-for="tag in product.tags" :key="tag" class="tag grey">{{ tag }}</span>
        </div>

        <section class="seo-intro mt12">
          <h2>为什么推荐这件商品</h2>
          <p>
            {{ product.title }} 属于{{ product.category || '母婴用品' }}类目，由{{ product.shop }}供货。
            页面价 ¥{{ product.price }}，较原价 ¥{{ product.originPrice }} 低
            ¥{{ (product.originPrice - product.price).toFixed(2) }}；
            按 {{ product.commissionRate }}% 佣金比例估算，成交后返利约 ¥{{ rebate.toFixed(2) }}。
          </p>
          <p class="seo-summary">
            选购提示：母婴用品优先看材质与适用月龄标签（如 A 类纯棉、食品级硅胶、PPSU），
            再比较单件价格；价格、库存与优惠券以跳转后的联盟页面为准。
          </p>
        </section>

        <section class="rebate-card" aria-labelledby="rebate-title">
          <div class="between">
            <div class="row gap6">
              <BaseIcon name="wallet" tone="green" :size="16" />
              <h2 id="rebate-title" class="h3">返利说明</h2>
            </div>
            <span class="tag gold">预估不可提现</span>
          </div>

          <div class="rebate-amount">
            <span class="mini-t muted">按当前展示价与 {{ product.commissionRate }}% 佣金比例估算</span>
            <div class="row gap4 mt4">
              <span class="num-big num">¥{{ rebate.toFixed(2) }}</span>
              <span class="mini-t muted">预估</span>
            </div>
          </div>

          <div class="ladder">
            <div v-for="(step, index) in LADDER" :key="step.key" class="l-step">
              <span class="dot" :class="{ on: index === 0 }" />
              <span class="l">{{ step.label }}</span>
              <span class="d">{{ step.desc }}</span>
              <span v-if="index < LADDER.length - 1" class="arrow"><BaseIcon name="chev" tone="muted" :size="10" /></span>
            </div>
          </div>

          <p class="tiny muted mt8">
            实际佣金以联盟回传为准，可能因优惠券、退货、超出归因窗口而变化；最终可提现金额以结算记录为准。
          </p>
        </section>

        <div class="sec">
          <h2 class="h3">商品信息</h2>
        </div>
        <div class="card info-card">
          <div class="field">
            <span class="k">平台</span>
            <span class="v">{{ platform.label }} · {{ product.shop }}</span>
          </div>
          <div class="field">
            <span class="k">佣金比例</span>
            <span class="v num">{{ product.commissionRate }}%</span>
          </div>
          <div class="field">
            <span class="k">归因窗口</span>
            <span class="v">点击后 24 小时内下单</span>
          </div>
          <div class="field">
            <span class="k">结算周期</span>
            <span class="v">确认收货后按联盟账期</span>
          </div>
        </div>

        <p v-if="jumpError" class="alert warn mt12" role="alert">
          <BaseIcon name="info" tone="orange" :size="14" />
          <span>{{ jumpError }}</span>
        </p>

        <p class="disclosure">
          该商品为推广链接，通过本页跳转成交我们可能获得佣金，不影响你的成交价格与售后权益。
          商品信息、价格、库存均由联盟接口提供，请以跳转后的平台页面为准。
        </p>

        <SiteFooter />
      </div>
    </main>

    <div class="actionbar">
      <button type="button" class="icon-col" @click="toggleFavorite">
        <BaseIcon name="heart" :tone="saved ? 'orange' : 'muted'" :size="20" />
        <span>{{ saved ? '已收藏' : '收藏' }}</span>
      </button>
      <button type="button" class="btn warm grow" :class="{ disabled: buying }" @click="buy">
        {{ buying ? '正在跳转…' : `去${platform.label}购买 · 返 ¥${rebate.toFixed(2)}` }}
      </button>
    </div>
  </div>
</template>
