export default defineNuxtConfig({
  compatibilityDate: '2025-07-15',
  devtools: { enabled: false },
  telemetry: false,

  css: ['~/assets/styles/base.scss', '~/assets/styles/pages.scss'],

  runtimeConfig: {
    // 服务端 SSR 直连后端；客户端走公网地址
    apiBaseServer: process.env.NUXT_API_BASE_SERVER || 'http://localhost:18090',
    public: {
      apiBase: process.env.NUXT_PUBLIC_API_BASE || 'http://localhost:18090',
      siteUrl: process.env.NUXT_PUBLIC_SITE_URL || 'http://localhost:3100',
      siteName: '芽芽成长'
    }
  },

  app: {
    head: {
      htmlAttrs: { lang: 'zh-CN' },
      charset: 'utf-8',
      viewport: 'width=device-width, initial-scale=1, viewport-fit=cover',
      titleTemplate: '%s · 芽芽成长',
      meta: [
        { name: 'theme-color', content: '#FFFBF5' },
        { name: 'format-detection', content: 'telephone=no' },
        { name: 'application-name', content: '芽芽成长' },
        { name: 'apple-mobile-web-app-title', content: '芽芽成长' },
        { name: 'apple-mobile-web-app-capable', content: 'yes' },
        { name: 'apple-mobile-web-app-status-bar-style', content: 'default' },
        { property: 'og:site_name', content: '芽芽成长' },
        { property: 'og:locale', content: 'zh_CN' },
        { name: 'twitter:card', content: 'summary_large_image' }
      ],
      link: [
        { rel: 'icon', type: 'image/png', href: '/icons/sparkle-green.png' },
        { rel: 'apple-touch-icon', href: '/icons/sparkle-green.png' },
        { rel: 'alternate', type: 'text/markdown', href: '/llms.txt', title: 'LLMs.txt' }
      ],
      script: [
        // Google 标签管理器（GTM）：GA4 等分析代码在 GTM 容器内配置
        { async: true, src: 'https://www.googletagmanager.com/gtm.js?id=GTM-PGNRVB9F' },
        {
          innerHTML:
            'window.dataLayer = window.dataLayer || []; function gtag(){dataLayer.push(arguments);} gtag(\'js\', new Date());'
        }
      ]
    }
  },

  routeRules: {
    // 内容页：SSR + 短周期 SWR，兼顾首屏可抓取与接口压力
    // 首页含登录态个性化区块（宝宝卡片），不做整页缓存
    '/food': { swr: 300 },
    '/shop': { swr: 300 },
    '/standards': { swr: 3600 },
    '/food/**': { swr: 600 },
    '/shop/**': { swr: 600 },

    // 登录后页面：客户端渲染，不参与索引（SPA 外壳用响应头补 noindex）
    '/login': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/growth': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/growth/**': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/mine': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/rebate': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/rebate/**': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } },
    '/baby/**': { ssr: false, headers: { 'x-robots-tag': 'noindex, nofollow' } }
  },

  nitro: {
    compressPublicAssets: true,
    routeRules: {
      '/icons/**': { headers: { 'cache-control': 'public, max-age=31536000, immutable' } }
    }
  },

  experimental: {
    payloadExtraction: false
  }
})
