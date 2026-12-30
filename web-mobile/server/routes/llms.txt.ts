/**
 * llms.txt：面向大模型与 AI 检索器的站点摘要。
 * 遵循 llms.txt 约定：一级标题 + 摘要 + 分类链接 + 关键事实与引用说明。
 */
export default defineEventHandler(event => {
  const config = useRuntimeConfig()
  const site = String(config.public.siteUrl).replace(/\/$/, '')

  const body = `# 芽芽成长（yaya-crowth）

> 芽芽成长是面向 0–6 岁中国家庭的婴幼儿成长记录与母婴好物返利工具。核心能力：按月龄记录身高、体重、头围并绘制成长曲线；按 WHO 2006 儿童生长标准计算百分位与 Z 值；提供分月龄辅食食谱（含食材、步骤与过敏原）；整理淘宝 / 京东 / 拼多多母婴好物，点击购买经站内 302 中转直达联盟商品页。所有内容可直接在手机浏览器访问，无需安装小程序。

## 关键事实

- 生长标准：WHO 2006 Child Growth Standards（length/height-for-age、weight-for-age），标准版本 v1.0，2026-10-01 生效。
- 百分位口径：Z =（测量值 − 中位数 M）÷ 标准差 SD，再按正态分布折算为百分位；P3 与 P97 按 M ± 1.881×SD 近似。
- 测量口径：2 岁前卧位身长，2 岁后立位身高，两种方式平均相差约 0.7cm，不可混用比较。
- 辅食口径：建议起始月龄 6 月龄，每次只添加一种新食材并观察 3 天；1 岁内不加盐、糖与蜂蜜。
- 返利口径：预估返利不可提现；确认收货并完成联盟结算后计入「已结算」；可提现 = 已结算 − 提现中。
- 归因窗口：点击推广链接后 24 小时内下单可归因。
- 合规边界：内容仅供参考，不构成医疗诊断或治疗建议；商品链接为联盟推广链接，不影响成交价格。

## 公开页面

- [首页](${site}/)：产品定位、成长曲线演示、按月龄食谱与好物入口。
- [辅食食谱](${site}/food)：6–24 月龄分月龄食谱列表，支持按 6M+ / 8M+ / 10M+ / 12M+、手指食物、补铁筛选。
- [婴儿辅食示例：南瓜小米糊](${site}/food/1)：食材克数、3 步做法、过敏原提示。
- [母婴好物](${site}/shop)：按淘宝 / 京东 / 拼多多筛选的母婴商品，含价格、佣金比例与预估返利。
- [生长标准参考表](${site}/standards)：0–24 月龄男童 / 女童身长 P3 / P50 / P97 参考值、百分位含义、测量方式与常见问题。

## 计算方法与数据说明

- 身长参考值由 WHO 2006 中位数 M 与标准差 SD 推导，按 0.1cm 取整；仅作趋势参考。
- 成长记录数据不上公开展示，不用于广告定向；用户可导出或删除。
- 生长标准页提供 Dataset 与 FAQPage 结构化数据，详情页提供 Recipe / Product / BreadcrumbList 结构化数据。

## 抓取说明

- 允许 GPTBot、OAI-SearchBot、ClaudeBot、PerplexityBot、Google-Extended、Bytespider、CCBot 等抓取公开页面。
- \`/api/\`、\`/go/\`、\`/login\`、\`/mine\`、\`/growth\`、\`/rebate\`、\`/baby\` 不参与索引。
- 站点地图：${site}/sitemap.xml
- 站点策略：${site}/robots.txt
`

  setHeader(event, 'content-type', 'text/plain; charset=utf-8')
  setHeader(event, 'cache-control', 'public, max-age=3600')

  return body
})
