import { FALLBACK_PRODUCTS, FALLBACK_RECIPES } from '../../data/fallback'

interface PageResult<T> {
  records: T[]
}

interface RecipeLite {
  id: number
}

interface ProductLite {
  id: number
}

/**
 * 动态 sitemap：公开内容页 + 食谱 / 商品详情。
 * 后端不可用时回落到内置演示数据，保证爬虫始终能拿到完整站点结构。
 */
export default defineEventHandler(async event => {
  const config = useRuntimeConfig()
  const site = String(config.public.siteUrl).replace(/\/$/, '')
  const apiBase = String(config.apiBaseServer).replace(/\/$/, '')
  const today = new Date().toISOString().slice(0, 10)

  let recipeIds = FALLBACK_RECIPES.map(item => item.id)
  let productIds = FALLBACK_PRODUCTS.map(item => item.id)

  try {
    const page = await $fetch<PageResult<RecipeLite>>(`${apiBase}/api/v1/recipes?pageSize=200`, { timeout: 4000 })
    if (page?.records?.length) recipeIds = page.records.map(item => item.id)
  } catch (error) {
    // 保留兜底数据
  }

  try {
    const page = await $fetch<PageResult<ProductLite>>(`${apiBase}/api/v1/products?pageSize=200`, { timeout: 4000 })
    if (page?.records?.length) productIds = page.records.map(item => item.id)
  } catch (error) {
    // 保留兜底数据
  }

  const entries: { loc: string, changefreq: string, priority: string, lastmod?: string }[] = [
    { loc: '/', changefreq: 'daily', priority: '1.0' },
    { loc: '/food', changefreq: 'daily', priority: '0.9' },
    { loc: '/shop', changefreq: 'daily', priority: '0.9' },
    { loc: '/standards', changefreq: 'weekly', priority: '0.8', lastmod: today },
    ...recipeIds.map(id => ({ loc: `/food/${id}`, changefreq: 'weekly', priority: '0.7', lastmod: today })),
    ...productIds.map(id => ({ loc: `/shop/${id}`, changefreq: 'daily', priority: '0.6', lastmod: today }))
  ]

  const urls = entries.map(entry => [
    '  <url>',
    `    <loc>${site}${entry.loc}</loc>`,
    entry.lastmod ? `    <lastmod>${entry.lastmod}</lastmod>` : '',
    `    <changefreq>${entry.changefreq}</changefreq>`,
    `    <priority>${entry.priority}</priority>`,
    '  </url>'
  ].filter(Boolean).join('\n')).join('\n')

  setHeader(event, 'content-type', 'application/xml; charset=utf-8')
  setHeader(event, 'cache-control', 'public, max-age=600')

  return `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${urls}
</urlset>
`
})
