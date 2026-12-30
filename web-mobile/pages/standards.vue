<script setup lang="ts">
import { referenceTable } from '~/utils/percentile'

const boyTable = referenceTable('boy')
const girlTable = referenceTable('girl')

const percentileMeaning = [
  { key: 'P3', text: '低于约 3% 的同龄宝宝，属于需要关注的低位区间，建议结合出生情况与喂养史咨询儿保医生。' },
  { key: 'P15', text: '低于约 15% 的同龄宝宝，处于正常偏下区间，重点观察趋势是否稳定。' },
  { key: 'P50', text: '同月龄中位数，一半宝宝高于此值、一半低于此值，是最常被引用的参考线。' },
  { key: 'P85', text: '高于约 85% 的同龄宝宝，处于正常偏高区间。' },
  { key: 'P97', text: '高于约 97% 的同龄宝宝，属于高位区间，需排除测量误差与快速追赶生长。' }
]

const faqItems = [
  {
    q: '宝宝身高在 P3 以下就是不正常吗？',
    a: '不一定。百分位描述的是相对位置，P3 以下提示需要关注，但判断是否异常还要看是否跨主百分位线持续下降、生长速度是否变慢、是否伴随体重下降或喂养困难。单次低于 P3 应复测并咨询儿保医生。'
  },
  {
    q: '为什么卧位身长和立位身高不能直接比较？',
    a: '2 岁前测量卧位身长，2 岁后测量立位身高。同一宝宝两种方式的结果平均相差约 0.7cm，混用会造成曲线出现不真实的跳变，因此每次记录都要标注测量方式。'
  },
  {
    q: '表格里的参考值是怎么算出来的？',
    a: '以 WHO 2006 儿童生长标准（0–24 月龄身长别年龄）的中位数 M 与标准差 SD 为基准，P3 与 P97 分别按 M − 1.881×SD 与 M + 1.881×SD 近似计算，并按 0.1cm 取整。'
  },
  {
    q: '男童和女童的标准差别有多大？',
    a: '同月龄女童身长中位数略低于男童，差距随月龄增加而扩大，因此必须按性别分别查表；用错标准会让百分位产生明显偏差。'
  },
  {
    q: '可以用这个表格判断是否需要就医吗？',
    a: '表格只用于趋势参考，不能替代诊断。出现以下情况建议就医：百分位跨两条主百分位线下降、连续两次测量下降、身高增长速率明显低于同龄、或伴随体重不增与喂养困难。'
  }
]

usePageSeo({
  title: '0–24 月龄宝宝身高标准表 · P3/P50/P97 参考值',
  description: 'WHO 2006 儿童生长标准 0–24 月龄身长别年龄参考表，男童与女童分别列出 P3、P50、P97 身长参考值，并说明百分位含义、卧位与立位测量差异、数据来源与版本。',
  keywords: ['宝宝身高标准表', '0-24月龄身长', 'WHO 2006 生长标准', '百分位', 'P3 P50 P97', '男童女童身高参考'],
  path: '/standards',
  modifiedAt: '2026-11-20T09:00:00+08:00',
  jsonLd: [
    {
      '@context': 'https://schema.org',
      '@type': 'Dataset',
      name: '0–24 月龄婴幼儿身长参考值（P3 / P50 / P97）',
      description: '基于 WHO 2006 儿童生长标准身长别年龄表推导的 P3、P50、P97 身长参考值，按性别与月龄分组。',
      inLanguage: 'zh-CN',
      isAccessibleForFree: true,
      license: 'https://www.who.int/tools/child-growth-standards',
      creator: { '@type': 'Organization', name: '芽芽成长' },
      variableMeasured: ['身长（cm）', '月龄（月）', '百分位'],
      temporalCoverage: '0-24 months',
      dateModified: '2026-11-20'
    },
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
      '@type': 'BreadcrumbList',
      itemListElement: [
        { '@type': 'ListItem', position: 1, name: '首页', item: '/' },
        { '@type': 'ListItem', position: 2, name: '生长标准', item: '/standards' }
      ]
    }
  ]
})
</script>

<template>
  <div class="page">
    <AppNav title="生长标准" back>
      <template #right>
        <NuxtLink class="nav-btn" to="/food" aria-label="查看辅食食谱">
          <BaseIcon name="bowl" tone="green" :size="19" />
        </NuxtLink>
      </template>
    </AppNav>

    <main id="main" class="page-scroll">
      <div class="scroll-inner safe-bottom">
        <nav class="breadcrumb" aria-label="面包屑">
          <NuxtLink to="/">首页</NuxtLink>
          <span>/</span>
          <span>生长标准</span>
        </nav>

        <section class="std-hero">
          <h1>0–24 月龄宝宝身高标准表（WHO 2006）</h1>
          <p class="lead">
            下表按性别与月龄列出 P3、P50、P97 三档身长参考值，用于判断宝宝在同龄人中的相对位置。
            参考值来自 WHO 2006 儿童生长标准的身长别年龄表，未做任何商业调整。
          </p>
          <p class="seo-summary">
            结论：先按性别选表，再按「月龄」查 P50 中位数与 P3/P97 区间；
            落在 P3–P97 之间通常属于正常范围，但真正需要关注的是连续 3 个月以上的趋势是否稳定在自身通道内。
          </p>
          <div class="seo-meta">
            <span class="tag green">WHO 2006</span>
            <span class="tag grey">标准版本 v1.0</span>
            <span class="tag grey">更新 2026-11-20</span>
          </div>
        </section>

        <section class="std-section" aria-labelledby="boy-table">
          <h2 id="boy-table">男童身长参考表（卧位身长，cm）</h2>
          <div class="table-wrap">
            <table class="data-table">
              <caption>男童 0–24 月龄身长 P3 / P50 / P97 参考值，数据来源 WHO 2006。</caption>
              <thead>
                <tr>
                  <th scope="col">月龄</th>
                  <th scope="col">P3</th>
                  <th scope="col">P50（中位数）</th>
                  <th scope="col">P97</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in boyTable" :key="`boy-${row.month}`">
                  <th scope="row">{{ row.month }} 月</th>
                  <td>{{ row.p3.toFixed(1) }}</td>
                  <td>{{ row.p50.toFixed(1) }}</td>
                  <td>{{ row.p97.toFixed(1) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="std-section" aria-labelledby="girl-table">
          <h2 id="girl-table">女童身长参考表（卧位身长，cm）</h2>
          <div class="table-wrap">
            <table class="data-table">
              <caption>女童 0–24 月龄身长 P3 / P50 / P97 参考值，数据来源 WHO 2006。</caption>
              <thead>
                <tr>
                  <th scope="col">月龄</th>
                  <th scope="col">P3</th>
                  <th scope="col">P50（中位数）</th>
                  <th scope="col">P97</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="row in girlTable" :key="`girl-${row.month}`">
                  <th scope="row">{{ row.month }} 月</th>
                  <td>{{ row.p3.toFixed(1) }}</td>
                  <td>{{ row.p50.toFixed(1) }}</td>
                  <td>{{ row.p97.toFixed(1) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="std-section" aria-labelledby="read-table">
          <h2 id="read-table">怎么看懂百分位</h2>
          <ul class="std-list">
            <li v-for="item in percentileMeaning" :key="item.key">
              <strong>{{ item.key }}</strong>：{{ item.text }}
            </li>
          </ul>
          <p class="cite">
            计算方式：Z =（测量值 − 中位数 M）÷ 标准差 SD，再按正态分布折算为百分位。
            例如 P63 表示高于约 63% 的同月龄、同性别宝宝。
          </p>
        </section>

        <section class="std-section" aria-labelledby="measure">
          <h2 id="measure">测量方式与常见误差</h2>
          <ul class="std-list">
            <li>2 岁前测量卧位身长：头贴测量板、双腿伸直、足底垂直，读数精确到 0.1cm。</li>
            <li>2 岁后测量立位身高：脚跟、臀、肩胛贴立柱，双眼平视，晨起测量更稳定。</li>
            <li>卧位与立位结果平均相差约 0.7cm，混用会让曲线出现跳变，记录时务必标注测量方式。</li>
            <li>单次测量受时间、姿势与哭闹影响，建议固定时间、固定方式连续记录。</li>
          </ul>
        </section>

        <section class="std-section" aria-labelledby="caveat">
          <h2 id="caveat">适用范围与免责声明</h2>
          <p>
            本表适用于足月健康儿童的趋势参考。早产儿应使用矫正月龄；存在内分泌、遗传或慢性疾病的孩子需按医生
            给出的个体化标准随访。本页内容不构成医学诊断或治疗建议。
          </p>
          <p class="cite">
            数据来源：WHO Child Growth Standards（2006），length-for-age 0–24 months。
            标准版本 v1.0，最近更新 2026-11-20。本站只做公开标准的整理与展示，不修改原始参考值。
          </p>
        </section>

        <FaqBlock :items="faqItems" title="生长标准常见问题" />

        <div class="card cell-card mt12">
          <NuxtLink class="cell" to="/food">
            <span class="ic warm"><BaseIcon name="bowl" tone="orange" :size="17" /></span>
            <span class="grow">
              <span class="t">按月龄选辅食食谱</span>
              <span class="s">高铁米粉、蔬菜泥、鱼类与手指食物</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <NuxtLink class="cell" to="/shop">
            <span class="ic"><BaseIcon name="bag" tone="green" :size="17" /></span>
            <span class="grow">
              <span class="t">母婴好物返利</span>
              <span class="s">喂养工具与洗护用品的联盟精选</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
          <NuxtLink class="cell" to="/login">
            <span class="ic blue"><BaseIcon name="growth" tone="green" :size="17" /></span>
            <span class="grow">
              <span class="t">记录并自动计算百分位</span>
              <span class="s">登录后按宝宝月龄生成曲线与解读</span>
            </span>
            <span class="end"><BaseIcon name="chev" tone="muted" :size="14" /></span>
          </NuxtLink>
        </div>

        <SiteFooter />
      </div>
    </main>
  </div>
</template>
