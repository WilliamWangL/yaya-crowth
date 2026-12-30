<script setup lang="ts">
/**
 * 全站共用的结构化数据：组织与站点。
 * 由 AI 抓取器（GPTBot / ClaudeBot / PerplexityBot 等）在首屏即可解析到站点定位。
 */
const config = useRuntimeConfig()
const siteUrl = String(config.public.siteUrl).replace(/\/$/, '')

const organization = {
  '@context': 'https://schema.org',
  '@type': 'Organization',
  name: '芽芽成长',
  alternateName: 'yaya-crowth',
  url: siteUrl,
  logo: `${siteUrl}/icons/sparkle-green.png`,
  description: '芽芽成长是面向 0–6 岁家庭的婴幼儿成长记录与母婴好物返利工具，提供成长曲线、百分位解读、辅食食谱与联盟好物返利。',
  knowsAbout: ['婴幼儿生长发育', 'WHO 儿童生长标准', '辅食添加', '母婴好物返利']
}

const website = {
  '@context': 'https://schema.org',
  '@type': 'WebSite',
  name: '芽芽成长',
  url: siteUrl,
  inLanguage: 'zh-CN',
  potentialAction: {
    '@type': 'SearchAction',
    target: `${siteUrl}/food?q={search_term_string}`,
    'query-input': 'required name=search_term_string'
  }
}
</script>

<template>
  <div class="app-shell">
    <a class="skip-link" href="#main">跳到主要内容</a>
    <JsonLd :data="[organization, website]" />
    <NuxtLayout>
      <NuxtPage />
    </NuxtLayout>
  </div>
</template>
