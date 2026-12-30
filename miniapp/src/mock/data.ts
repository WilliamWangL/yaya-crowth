/**
 * 演示数据（V1.0 前端联调阶段）
 * 正式版本由服务端接口返回，字段与 types 中定义保持一致。
 */
import { AppState, Product, Recipe } from '../types'

export const RECIPES: Recipe[] = [
  {
    id: 'r1',
    title: '南瓜小米糊',
    monthMin: 6,
    minutes: 15,
    tags: ['高铁', '易消化'],
    allergens: [],
    tone: 1,
    intro: '南瓜自然回甜，小米温和好吸收，适合刚开始接触辅食的宝宝。',
    ingredients: [
      { name: '贝贝南瓜', amount: '50g' },
      { name: '小米', amount: '15g' },
      { name: '温水', amount: '120ml' }
    ],
    steps: [
      '小米淘洗后浸泡 20 分钟，南瓜去皮切小块。',
      '小米加水小火煮 10 分钟至开花，加入南瓜继续煮 5 分钟。',
      '稍放凉后用料理棒打成细腻糊状，温度降至 40℃ 左右再喂。'
    ],
    tip: '首次尝试南瓜时单独添加，连续观察 3 天有无皮疹、腹泻。'
  },
  {
    id: 'r2',
    title: '西兰花土豆泥',
    monthMin: 7,
    minutes: 20,
    tags: ['蔬菜', '维生素 C'],
    allergens: [],
    tone: 2,
    video: true,
    intro: '西兰花富含维生素 C 与膳食纤维，搭配土豆口感绵密。',
    ingredients: [
      { name: '西兰花', amount: '40g' },
      { name: '土豆', amount: '60g' },
      { name: '配方奶', amount: '30ml' }
    ],
    steps: [
      '西兰花淡盐水浸泡 10 分钟后冲洗干净，取花朵部分。',
      '土豆去皮切块，与西兰花一起蒸 12 分钟至软烂。',
      '加入配方奶压成泥，过筛一次口感更细。'
    ],
    tip: '西兰花梗纤维较粗，8 月龄前只取花球部分。'
  },
  {
    id: 'r3',
    title: '鳕鱼胡萝卜粥',
    monthMin: 8,
    minutes: 25,
    tags: ['DHA', '补铁'],
    allergens: ['鱼类'],
    tone: 4,
    video: true,
    intro: '鳕鱼刺少肉嫩，是宝宝尝试鱼类的常见选择。',
    ingredients: [
      { name: '鳕鱼', amount: '25g' },
      { name: '胡萝卜', amount: '30g' },
      { name: '大米', amount: '20g' }
    ],
    steps: [
      '大米提前浸泡 30 分钟，加水煮成软烂粥底。',
      '鳕鱼蒸 8 分钟，仔细去刺后压碎；胡萝卜蒸熟压泥。',
      '将鳕鱼与胡萝卜拌入粥中，再煮 2 分钟即可。'
    ],
    tip: '鱼类属于常见过敏原，首次添加量控制在 1 小勺并观察 3 天。'
  },
  {
    id: 'r4',
    title: '蛋黄豆腐羹',
    monthMin: 8,
    minutes: 18,
    tags: ['优质蛋白', '软嫩'],
    allergens: ['蛋类', '大豆'],
    tone: 3,
    intro: '蛋黄与嫩豆腐搭配，口感滑嫩，适合练习吞咽。',
    ingredients: [
      { name: '熟蛋黄', amount: '1 个' },
      { name: '嫩豆腐', amount: '40g' },
      { name: '温水', amount: '60ml' }
    ],
    steps: [
      '蛋黄压碎，嫩豆腐焯水 1 分钟后压成泥。',
      '两者混合加入温水调匀，小火蒸 8 分钟。',
      '放温后滴 1 滴核桃油即可。'
    ],
    tip: '蛋类、大豆均为常见过敏原，建议在白天添加便于观察。'
  },
  {
    id: 'r5',
    title: '苹果山药蒸糕',
    monthMin: 10,
    minutes: 30,
    tags: ['手指食物', '无糖'],
    allergens: ['小麦'],
    tone: 5,
    intro: '锻炼抓握的软蒸糕，不加糖也自带苹果清甜。',
    ingredients: [
      { name: '苹果', amount: '60g' },
      { name: '铁棍山药', amount: '80g' },
      { name: '低筋面粉', amount: '25g' }
    ],
    steps: [
      '山药蒸熟压泥，苹果擦成细丝。',
      '混合面粉搅拌至无干粉，倒入模具八分满。',
      '水开后蒸 15 分钟，焖 3 分钟再开盖脱模。'
    ],
    tip: '切成成人小指粗细的条状，方便宝宝抓握。'
  },
  {
    id: 'r6',
    title: '牛肉时蔬软饭',
    monthMin: 12,
    minutes: 35,
    tags: ['补铁', '主食'],
    allergens: [],
    tone: 6,
    intro: '牛肉含血红素铁，搭配时蔬做成软饭，接近家庭餐。',
    ingredients: [
      { name: '牛里脊', amount: '30g' },
      { name: '大米', amount: '35g' },
      { name: '西葫芦', amount: '25g' }
    ],
    steps: [
      '牛肉逆纹切末，用少量淀粉抓匀；西葫芦切小丁。',
      '大米煮至八成熟，加入牛肉末煮 8 分钟。',
      '最后加入西葫芦丁煮 5 分钟，收至软饭状态。'
    ],
    tip: '1 岁内不加盐、酱油，可用洋葱天然提味。'
  }
]

export const PRODUCTS: Product[] = [
  {
    id: 'p1',
    platform: 'taobao',
    title: '有机高铁米粉 婴儿辅食 6 月龄+ 250g',
    shop: '天猫超市',
    price: 69,
    originPrice: 89,
    commissionRate: 6,
    sales: '月销 2.4 万',
    tags: ['高铁', '无添加糖'],
    tone: 1
  },
  {
    id: 'p2',
    platform: 'jd',
    title: '宝宝学饮杯 防呛重力球吸管杯 240ml',
    shop: '京东自营',
    price: 89,
    originPrice: 119,
    commissionRate: 8,
    sales: '月销 8600',
    tags: ['PPSU', '防漏'],
    tone: 4
  },
  {
    id: 'p3',
    platform: 'pdd',
    title: '纯棉纱布浴巾 六层加厚 90×90cm',
    shop: '洁丽雅旗舰店',
    price: 39.9,
    originPrice: 59.9,
    commissionRate: 5,
    sales: '已拼 3.1 万件',
    tags: ['A 类', '纯棉'],
    tone: 2
  },
  {
    id: 'p4',
    platform: 'taobao',
    title: '婴儿润肤霜 无香精 保湿面霜 50g',
    shop: '红色小象旗舰店',
    price: 128,
    originPrice: 158,
    commissionRate: 10,
    sales: '月销 1.2 万',
    tags: ['敏感肌', '无香精'],
    tone: 5
  },
  {
    id: 'p5',
    platform: 'jd',
    title: '硅胶辅食碗 吸盘防摔 带盖 300ml',
    shop: 'babycare 京东自营',
    price: 79,
    originPrice: 99,
    commissionRate: 7,
    sales: '月销 5400',
    tags: ['食品级硅胶', '可蒸煮'],
    tone: 3
  },
  {
    id: 'p6',
    platform: 'pdd',
    title: '婴儿爬行垫 XPE 双面加厚 180×200cm',
    shop: '澳乐母婴专营店',
    price: 159,
    originPrice: 229,
    commissionRate: 12,
    sales: '已拼 9200 件',
    tags: ['可折叠', '易清洁'],
    tone: 6
  }
]

export function createInitialState(): AppState {
  return {
    authed: false,
    nickname: '芽芽妈妈',
    babies: [
      {
        id: 'b1',
        name: '小满',
        gender: 'girl',
        birthday: '2026-03-18',
        birthHeight: 50,
        birthWeight: 3.25,
        tone: 0,
        relation: '妈妈'
      }
    ],
    currentBabyId: 'b1',
    records: [
      {
        id: 'g0',
        babyId: 'b1',
        date: '2026-03-18',
        height: 50,
        weight: 3.25,
        head: 34,
        measure: 'lying',
        recorder: '妈妈',
        source: 'clinic',
        note: '出生身长（医院测量）'
      },
      {
        id: 'g1',
        babyId: 'b1',
        date: '2026-06-18',
        height: 60.2,
        weight: 6,
        head: 39.8,
        measure: 'lying',
        recorder: '妈妈',
        source: 'clinic',
        note: '3 月龄体检'
      },
      {
        id: 'g2',
        babyId: 'b1',
        date: '2026-07-18',
        height: 62.4,
        weight: 6.6,
        head: 40.9,
        measure: 'lying',
        recorder: '妈妈',
        source: 'self'
      },
      {
        id: 'g3',
        babyId: 'b1',
        date: '2026-08-18',
        height: 64.2,
        weight: 7.1,
        head: 41.7,
        measure: 'lying',
        recorder: '爸爸',
        source: 'collab'
      },
      {
        id: 'g4',
        babyId: 'b1',
        date: '2026-09-18',
        height: 65.9,
        weight: 7.5,
        head: 42.3,
        measure: 'lying',
        recorder: '妈妈',
        source: 'self'
      },
      {
        id: 'g5',
        babyId: 'b1',
        date: '2026-10-18',
        height: 67.3,
        weight: 7.9,
        head: 42.9,
        measure: 'lying',
        recorder: '妈妈',
        source: 'self'
      },
      {
        id: 'g6',
        babyId: 'b1',
        date: '2026-11-18',
        height: 68.6,
        weight: 8.2,
        head: 43.4,
        measure: 'lying',
        recorder: '妈妈',
        source: 'self',
        note: '社区体检，卧位身长'
      }
    ],
    favorites: ['r2'],
    rebates: [
      {
        id: 'rb1',
        platform: 'taobao',
        title: '有机高铁米粉 婴儿辅食 6 月龄+ 250g',
        orderNo: 'TB202611200001',
        amount: 69,
        commission: 4.14,
        status: 'PENDING',
        createdAt: '2026-11-20 10:24',
        note: '订单已付款，待联盟确认收货'
      },
      {
        id: 'rb2',
        platform: 'jd',
        title: '宝宝学饮杯 防呛重力球吸管杯 240ml',
        orderNo: 'JD202611180032',
        amount: 89,
        commission: 7.12,
        status: 'CONFIRMED',
        createdAt: '2026-11-18 21:02',
        note: '已确认收货，等待结算周期'
      },
      {
        id: 'rb3',
        platform: 'pdd',
        title: '纯棉纱布浴巾 六层加厚 90×90cm',
        orderNo: 'PDD202611090078',
        amount: 39.9,
        commission: 2.0,
        status: 'SETTLED',
        createdAt: '2026-11-09 15:41',
        note: '已结算至可提现余额'
      },
      {
        id: 'rb4',
        platform: 'taobao',
        title: '婴儿润肤霜 无香精 保湿面霜 50g',
        orderNo: 'TB202611030014',
        amount: 128,
        commission: 12.8,
        status: 'WITHDRAWING',
        createdAt: '2026-11-03 09:12',
        note: '提现申请审核中'
      },
      {
        id: 'rb5',
        platform: 'pdd',
        title: '婴儿爬行垫 XPE 双面加厚 180×200cm',
        amount: 159,
        commission: 19.08,
        status: 'ESTIMATED',
        createdAt: '2026-11-24 20:55',
        note: '下单未付款，预估金额不可提现'
      },
      {
        id: 'rb6',
        platform: 'jd',
        title: '硅胶辅食碗 吸盘防摔 带盖 300ml',
        orderNo: 'JD202610280019',
        amount: 79,
        commission: 5.53,
        status: 'INVALID',
        createdAt: '2026-10-28 11:30',
        note: '订单取消，预估佣金已失效'
      },
      {
        id: 'rb7',
        platform: 'taobao',
        title: '轻便折叠婴儿推车 可坐可躺',
        orderNo: 'TB202609300006',
        amount: 899,
        commission: 26.97,
        status: 'SETTLED',
        createdAt: '2026-09-30 20:18',
        note: '已结算至可提现余额'
      }
    ],
    withdrawing: 12.8,
    recipes: RECIPES,
    products: PRODUCTS,
    wallet: null
  }
}
