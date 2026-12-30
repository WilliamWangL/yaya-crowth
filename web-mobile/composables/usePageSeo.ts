interface SeoInput {
  /** 页面标题，会套用 `%s · 芽芽成长` 模板 */
  title: string
  description: string
  /** 站内路径，用于 canonical 与 og:url，如 /food/1 */
  path: string
  keywords?: string[]
  image?: string
  type?: 'website' | 'article'
  publishedAt?: string
  modifiedAt?: string
  noindex?: boolean
  /** 结构化数据，会输出为 application/ld+json */
  jsonLd?: Record<string, unknown> | Record<string, unknown>[]
}

/**
 * 统一的页面 SEO / GEO 头信息。
 * SSR 时直接写进首屏 HTML，爬虫与 AI 抓取器无需执行 JS 即可拿到标题、摘要与结构化数据。
 */
export function usePageSeo(input: SeoInput) {
  const config = useRuntimeConfig()
  const siteUrl = String(config.public.siteUrl).replace(/\/$/, '')
  const siteName = String(config.public.siteName)
  const url = `${siteUrl}${input.path}`
  const image = input.image || `${siteUrl}/icons/sparkle-green.png`
  const robots = input.noindex ? 'noindex, nofollow' : 'index, follow, max-image-preview:large'

  useSeoMeta({
    title: input.title,
    description: input.description,
    keywords: input.keywords?.join('，'),
    robots,
    ogTitle: input.title,
    ogDescription: input.description,
    ogType: input.type || 'website',
    ogUrl: url,
    ogImage: image,
    ogSiteName: siteName,
    twitterCard: 'summary_large_image',
    twitterTitle: input.title,
    twitterDescription: input.description,
    twitterImage: image
  })

  useHead({
    link: [{ rel: 'canonical', href: url }],
    meta: input.publishedAt
      ? [
          { property: 'article:published_time', content: input.publishedAt },
          { property: 'article:modified_time', content: input.modifiedAt || input.publishedAt }
        ]
      : []
  })

  if (input.jsonLd) {
    const blocks = Array.isArray(input.jsonLd) ? input.jsonLd : [input.jsonLd]
    useHead({
      script: blocks.map(block => ({
        type: 'application/ld+json',
        innerHTML: JSON.stringify(block)
      }))
    })
  }

  return { siteUrl, siteName, url }
}
