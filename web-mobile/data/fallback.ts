import type { ProductCardDto, RecipeDetailDto } from '~/types/api'

/**
 * 内容兜底数据：与后端演示数据保持一致。
 * 作用有两个：SSR 时后端不可用仍能输出可抓取的正文；前端断网时保留可读内容。
 */
export const FALLBACK_RECIPES: RecipeDetailDto[] = [
  {
    id: 1,
    title: '南瓜小米糊',
    subtitle: '自然回甜的入门米糊',
    monthsMin: 6,
    minutes: 15,
    difficulty: 'EASY',
    tags: ['高铁', '易消化'],
    allergens: [],
    favorited: false,
    summary: '南瓜自然回甜，小米温和好吸收，适合刚开始接触辅食的宝宝。',
    tip: '首次尝试南瓜时单独添加，连续观察 3 天有无皮疹、腹泻。',
    ingredients: [
      { name: '贝贝南瓜', amount: '50g' },
      { name: '小米', amount: '15g' },
      { name: '温水', amount: '120ml' }
    ],
    steps: [
      { stepNo: 1, content: '小米淘洗后浸泡 20 分钟，南瓜去皮切小块。' },
      { stepNo: 2, content: '小米加水小火煮 10 分钟至开花，加入南瓜继续煮 5 分钟。' },
      { stepNo: 3, content: '稍放凉后用料理棒打成细腻糊状，温度降至 40℃ 左右再喂。' }
    ]
  },
  {
    id: 2,
    title: '西兰花土豆泥',
    subtitle: '绵密口感，补充维生素 C',
    monthsMin: 7,
    minutes: 20,
    difficulty: 'EASY',
    tags: ['蔬菜', '维生素C'],
    allergens: [],
    favorited: false,
    summary: '西兰花富含维生素 C 与膳食纤维，搭配土豆口感绵密。',
    tip: '西兰花梗纤维较粗，8 月龄前只取花球部分。',
    ingredients: [
      { name: '西兰花', amount: '40g' },
      { name: '土豆', amount: '60g' },
      { name: '配方奶', amount: '30ml' }
    ],
    steps: [
      { stepNo: 1, content: '西兰花淡盐水浸泡 10 分钟后冲洗干净，取花朵部分。' },
      { stepNo: 2, content: '土豆去皮切块，与西兰花一起蒸 12 分钟至软烂。' },
      { stepNo: 3, content: '加入配方奶压成泥，过筛一次口感更细。' }
    ]
  },
  {
    id: 3,
    title: '鳕鱼胡萝卜粥',
    subtitle: '刺少肉嫩，尝试鱼类',
    monthsMin: 8,
    minutes: 25,
    difficulty: 'MEDIUM',
    tags: ['DHA', '补铁'],
    allergens: ['鱼类'],
    favorited: false,
    summary: '鳕鱼刺少肉嫩，是宝宝尝试鱼类的常见选择。',
    tip: '鱼类属于常见过敏原，首次添加量控制在 1 小勺并观察 3 天。',
    ingredients: [
      { name: '鳕鱼', amount: '25g' },
      { name: '胡萝卜', amount: '30g' },
      { name: '大米', amount: '20g' }
    ],
    steps: [
      { stepNo: 1, content: '大米提前浸泡 30 分钟，加水煮成软烂粥底。' },
      { stepNo: 2, content: '鳕鱼蒸 8 分钟，仔细去刺后压碎；胡萝卜蒸熟压泥。' },
      { stepNo: 3, content: '将鳕鱼与胡萝卜拌入粥中，再煮 2 分钟即可。' }
    ]
  }
]

export const FALLBACK_PRODUCTS: ProductCardDto[] = [
  {
    id: 1,
    platformCode: 'TAOBAO',
    platformName: '淘宝',
    title: '有机高铁米粉 婴儿辅食 6 月龄+ 250g',
    subtitle: '天猫超市',
    price: 69,
    originPrice: 89,
    commissionRatePercent: 6,
    commissionAmount: 4.14,
    category: '辅食',
    tags: ['高铁', '无添加糖']
  },
  {
    id: 2,
    platformCode: 'JD',
    platformName: '京东',
    title: '宝宝学饮杯 防呛重力球吸管杯 240ml',
    subtitle: '京东自营',
    price: 89,
    originPrice: 119,
    commissionRatePercent: 8,
    commissionAmount: 7.12,
    category: '喂养',
    tags: ['PPSU', '防漏']
  },
  {
    id: 3,
    platformCode: 'PDD',
    platformName: '拼多多',
    title: '纯棉纱布浴巾 六层加厚 90×90cm',
    subtitle: '洁丽雅旗舰店',
    price: 39.9,
    originPrice: 59.9,
    commissionRatePercent: 5,
    commissionAmount: 2,
    category: '洗护',
    tags: ['A类', '纯棉']
  },
  {
    id: 5,
    platformCode: 'JD',
    platformName: '京东',
    title: '硅胶辅食碗 吸盘防摔 带盖 300ml',
    subtitle: 'babycare 京东自营',
    price: 79,
    originPrice: 99,
    commissionRatePercent: 7,
    commissionAmount: 5.53,
    category: '喂养',
    tags: ['食品级硅胶', '可蒸煮']
  }
]

export function fallbackRecipePage(pageSize = 50) {
  return {
    records: FALLBACK_RECIPES,
    page: 1,
    pageSize,
    total: FALLBACK_RECIPES.length
  }
}

export function fallbackProductPage(pageSize = 50) {
  return {
    records: FALLBACK_PRODUCTS,
    page: 1,
    pageSize,
    total: FALLBACK_PRODUCTS.length
  }
}
