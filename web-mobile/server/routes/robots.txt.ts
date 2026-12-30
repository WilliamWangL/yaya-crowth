/**
 * robots.txt：公开内容全量放行，同时显式欢迎主流 AI 抓取器（GEO）。
 * 登录后页面与联盟中转端点不参与索引。
 */
export default defineEventHandler(event => {
  const config = useRuntimeConfig()
  const site = String(config.public.siteUrl).replace(/\/$/, '')

  const aiBots = [
    'GPTBot',
    'OAI-SearchBot',
    'ChatGPT-User',
    'ClaudeBot',
    'Claude-SearchBot',
    'PerplexityBot',
    'Perplexity-User',
    'Google-Extended',
    'Applebot-Extended',
    'Bytespider',
    'CCBot',
    'Amazonbot',
    'Meta-ExternalAgent',
    'cohere-ai'
  ]

  const lines = [
    '# 芽芽成长 · robots.txt',
    '# 公开内容（首页 / 辅食 / 好物 / 生长标准）允许任何爬虫抓取，含 AI 训练与检索抓取器。',
    '',
    'User-agent: *',
    'Allow: /',
    'Disallow: /api/',
    'Disallow: /go/',
    'Disallow: /login',
    'Disallow: /mine',
    'Disallow: /growth',
    'Disallow: /rebate',
    'Disallow: /baby',
    '',
    ...aiBots.flatMap(bot => [
      `User-agent: ${bot}`,
      'Allow: /',
      'Disallow: /api/',
      'Disallow: /go/',
      'Disallow: /login',
      'Disallow: /mine',
      'Disallow: /growth',
      'Disallow: /rebate',
      'Disallow: /baby',
      ''
    ]),
    `Sitemap: ${site}/sitemap.xml`,
    `# LLM 友好摘要: ${site}/llms.txt`
  ]

  setHeader(event, 'content-type', 'text/plain; charset=utf-8')
  setHeader(event, 'cache-control', 'public, max-age=3600')

  return `${lines.join('\n')}\n`
})
