<script setup lang="ts">
import type { ProductCardDto } from '~/types/api'
import { FALLBACK_PRODUCTS } from '~/data/fallback'
import { toProduct } from '~/utils/adapters'
import { PLATFORM, PLATFORM_TABS } from '~/utils/constants'

const { data: cardList } = await useAsyncData('shop-list', () => loadProductCards(50), {
  default: () => FALLBACK_PRODUCTS as ProductCardDto[]
})

const products = computed(() => (cardList.value || []).map(toProduct))
const tab = ref<'all' | 'taobao' | 'jd' | 'pdd'>('all')
const list = computed(() => products.value.filter(item => (tab.value === 'all' ? true : item.platform === tab.value)))

const faqItems = [
  {
    q: '「预估返」和「已结算」有什么区别？',
    a: '预估返是按页面展示价与佣金比例算出的参考值，下单未付款时就存在，不可提现；确认收货并等联盟完成结算后金额才变为已结算，此时计入可提现余额。'
  },
  {
    q: '点击购买后会跳到哪里？',
    a: '点击「去购买」会先向后端创建一条推广点击记录（含 clickId），随后浏览器直接 302 跳转到对应联盟中转地址，再进入淘宝、京东或拼多多商品页。归因窗口为点击后 24 小时。'
  },
  {
    q: '价格和库存为什么和平台不一致？',
    a: '页面展示价来自联盟接口的缓存快照，可能有几分钟延迟；优惠券、活动价、库存与运费都以跳转后的平台页面为准，本站不对价格做承诺。'
  }
]

usePageSeo({
  title: '母婴好物 · 淘宝京东拼多多返利精选',
  description: '芽芽成长母婴好物精选：高铁米粉、学饮杯、纯棉纱布浴巾、硅胶辅食碗等，标注平台、标价、佣金比例与预估返利。点击购买经站内 302 直达联盟商品页，归因窗口 24 小时。',
  keywords: ['母婴好物', '婴儿辅食工具', '宝宝学饮杯', '母婴返利', '淘宝联盟', '京东联盟', '多多进宝'],
  path: '/shop',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'ItemList',
      name: '母婴好物返利精选',
      numberOfItems: products.value.length,
      itemListElement: products.value.map((item, index) => ({
        '@type': 'ListItem',
        position: index + 1,
        name: item.title,
        url: `/shop/${item.id}`
      }))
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
    <AppNav title="好物" align="left">
      <template #right>
        <NuxtLink class="nav-btn" to="/rebate" aria-label="返利中心">
          <BaseIcon name="wallet" tone="ink" :size="19" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <nav class="breadcrumb" aria-label="面包屑">
          <NuxtLink to="/">首页</NuxtLink>
          <span>/</span>
          <span>母婴好物</span>
        </nav>

        <section class="seo-intro">
          <h1>买对不买贵：母婴好物的三类刚需</h1>
          <p>
            页面只保留三类高频刚需：喂养工具（高铁米粉、辅食碗、学饮杯）、洗护用品（纱布浴巾、口水巾）
            与出行喂养配件。每件商品标注平台、页面价与原价，并给出按佣金比例计算的预估返利。
          </p>
          <p class="seo-summary">
            挑选结论：6 月龄前优先高铁米粉与软头勺；8 月龄后增加吸盘碗与学饮杯；洗护类认准 A 类纯棉与
            无荧光剂。价格与库存以跳转后的联盟页面为准。
          </p>
          <div class="seo-meta">
            <span class="tag grey">淘宝联盟</span>
            <span class="tag grey">京东联盟</span>
            <span class="tag grey">多多进宝</span>
            <span class="tag green">归因 24 小时</span>
          </div>
        </section>

        <div class="shop-hero">
          <div class="grow">
            <h2 class="h3">来自三个平台的母婴好物</h2>
            <p class="mini-t shop-sub">价格与库存以跳转后的联盟页面为准</p>
          </div>
          <span class="shop-badge">
            <BaseIcon name="sparkle" tone="white" :size="13" />
            <span>返利最高 12%</span>
          </span>
        </div>

        <div class="chip-scroll">
          <div class="chip-row" role="tablist" aria-label="按平台筛选商品">
            <button
              v-for="item in PLATFORM_TABS"
              :key="item.key"
              type="button"
              class="chip"
              :class="{ on: tab === item.key }"
              role="tab"
              :aria-selected="tab === item.key"
              @click="tab = item.key"
            >
              {{ item.label }}
            </button>
          </div>
        </div>

        <p class="rebate-explain">
          <BaseIcon name="info" tone="green" :size="14" />
          <span class="tiny">
            标价为页面展示价，实际以跳转后的联盟商品页为准；「预估返」在订单确认收货并通过结算周期后才可提现。
          </span>
        </p>

        <div class="shop-list">
          <NuxtLink v-for="item in list" :key="item.id" class="prod" :to="`/shop/${item.id}`">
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

        <FaqBlock :items="faqItems" title="返利与跳转说明" />

        <p class="disclosure">
          本页商品链接为推广链接，通过链接成交我们可能获得佣金，不影响你的成交价格。
          返利金额与结算规则以返利中心说明为准。
        </p>

        <SiteFooter />
      </div>
    </main>
  </div>
</template>
