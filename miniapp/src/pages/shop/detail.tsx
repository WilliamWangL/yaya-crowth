import Taro, { useRouter } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useEffect, useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import Sheet from '../../components/Sheet'
import { PRODUCTS } from '../../mock/data'
import { PLATFORM } from '../../constants/rebate'
import { getState, refreshState, updateState } from '../../services/store'
import { addFavorite, productDetail, promotionClick, removeFavorite } from '../../services/api'
import type { PromotionDto } from '../../services/api'
import { toProduct } from '../../services/adapter'
import type { Product } from '../../types'
import './detail.scss'

const LADDER = [
  { key: 'ESTIMATED', label: '预估', desc: '下单未付款' },
  { key: 'PENDING', label: '待确认', desc: '已付款待收货' },
  { key: 'SETTLED', label: '已结算', desc: '进入可提现' }
]

export default function ShopDetail() {
  const router = useRouter()
  const fallback = PRODUCTS.find(item => item.id === router.params.id) || PRODUCTS[0]
  const [product, setProduct] = useState<Product>(() => {
    return getState().products.find(item => item.id === router.params.id) || fallback
  })
  const [favorites, setFavorites] = useState<string[]>(getState().favorites)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [buying, setBuying] = useState(false)
  const saved = favorites.includes(product.id)
  const rebate = product.price * product.commissionRate / 100
  const platform = PLATFORM[product.platform]

  useEffect(() => {
    refreshState().then(next => setFavorites(next.favorites))
    const numericId = Number(product.id)
    if (Number.isFinite(numericId) && String(numericId) === product.id) {
      productDetail(numericId)
        .then(dto => setProduct(toProduct(dto)))
        .catch(() => {
          // 保留缓存内容
        })
    }
  }, [])

  const toggleFav = async () => {
    const numericId = Number(product.id)
    if (!Number.isFinite(numericId)) return
    try {
      if (saved) {
        await removeFavorite('PRODUCT', numericId)
      } else {
        await addFavorite('PRODUCT', numericId)
      }
      const next = saved ? favorites.filter(f => f !== product.id) : [...favorites, product.id]
      setFavorites(next)
      updateState({ favorites: next })
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '操作失败', icon: 'none' })
    }
  }

  const copyPromotion = async (promotion: PromotionDto) => {
    const text = promotion.copyText || promotion.redirectUrl
    // #ifdef H5
    try {
      await navigator.clipboard.writeText(text)
      Taro.showToast({ title: '推广链接已复制，请在浏览器打开', icon: 'none' })
      return
    } catch (e) {
      // 浏览器剪贴板不可用时降级到 Taro 实现
    }
    // #endif
    await Taro.setClipboardData({ data: text })
    Taro.showToast({ title: '推广链接已复制，请在浏览器打开', icon: 'none' })
  }

  const goBuy = async (forceCopy = false) => {
    setConfirmOpen(false)
    const numericId = Number(product.id)
    if (!Number.isFinite(numericId) || buying) {
      Taro.showToast({ title: '商品信息加载中，请稍后再试', icon: 'none' })
      return
    }
    setBuying(true)
    try {
      const promotion = await promotionClick(numericId, `pc-${Date.now()}`)
      if (promotion.status !== 'READY') {
        Taro.showToast({ title: '推广链接生成失败，请稍后重试', icon: 'none' })
        return
      }
      if (!forceCopy && promotion.miniProgram?.appId) {
        // #ifndef H5
        try {
          await Taro.navigateToMiniProgram({
            appId: promotion.miniProgram.appId,
            path: promotion.miniProgram.path,
            extraData: { clickId: promotion.clickId, productId: numericId }
          })
          Taro.showToast({ title: `正在打开${platform.label}小程序`, icon: 'none' })
          return
        } catch (err) {
          const errMsg = String((err as { errMsg?: string })?.errMsg || '')
          if (errMsg.includes('cancel')) return
          // 跳转失败（未配置关联、版本过低等）时降级为复制链接
        }
        // #endif
      }
      // #ifdef H5
      if (!forceCopy) {
        window.location.href = promotion.redirectUrl
        return
      }
      // #endif
      await copyPromotion(promotion)
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '跳转失败，请稍后重试', icon: 'none' })
    } finally {
      setBuying(false)
    }
  }

  return (
    <View className="page">
      <NavBar
        title="商品详情"
        back
        right={
          <View className="nav-btn" onClick={() => Taro.showToast({ title: '分享功能开发中', icon: 'none' })}>
            <Icon name="share" tone="ink" size={18} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className={`prod-hero t${product.tone}`}>
          <Icon name="bag" tone="green" size={72} />
          <View className="pf-float">
            <Text className={platform.className}>{platform.label}</Text>
          </View>
        </View>

        <View className="prod-detail">
          <View className="price-row">
            <Text className="now"><Text>¥</Text>{product.price}</Text>
            <Text className="was">¥{product.originPrice}</Text>
            <Text className="rebate">预估返 ¥{rebate.toFixed(2)}</Text>
          </View>
          <View className="h2 mt8">{product.title}</View>
          <View className="row gap6 mt6">
            <Text className="mini-t muted">{product.shop}</Text>
            <View className="dot-sep" />
            <Text className="mini-t muted">{product.sales}</Text>
          </View>
          <View className="tags mt8">
            {product.tags.map(tag => (
              <Text key={tag} className="tag grey">{tag}</Text>
            ))}
          </View>

          <View className="rebate-card">
            <View className="between">
              <View className="row gap6">
                <Icon name="wallet" tone="green" size={16} />
                <Text className="h3">返利说明</Text>
              </View>
              <Text className="tag gold">预估不可提现</Text>
            </View>

            <View className="rebate-amount">
              <Text className="mini-t muted">按当前展示价与 {product.commissionRate}% 佣金比例估算</Text>
              <View className="row gap4 mt4">
                <Text className="num-big num">¥{rebate.toFixed(2)}</Text>
                <Text className="mini-t muted">预估</Text>
              </View>
            </View>

            <View className="ladder">
              {LADDER.map((step, index) => (
                <View key={step.key} className="l-step">
                  <View className={`dot ${index === 0 ? 'on' : ''}`} />
                  <Text className="l">{step.label}</Text>
                  <Text className="d">{step.desc}</Text>
                  {index < LADDER.length - 1 ? <View className="arrow"><Icon name="chev" tone="muted" size={10} /></View> : null}
                </View>
              ))}
            </View>

            <Text className="tiny muted mt8">
              实际佣金以联盟回传为准，可能因优惠券、退货、超出归因窗口而变化；最终可提现金额以结算记录为准。
            </Text>
          </View>

          <View className="sec">
            <Text className="h3">商品信息</Text>
          </View>
          <View className="card info-card">
            <View className="field">
              <Text className="k">平台</Text>
              <Text className="v">{platform.label} · {product.shop}</Text>
            </View>
            <View className="field">
              <Text className="k">佣金比例</Text>
              <Text className="v num">{product.commissionRate}%</Text>
            </View>
            <View className="field">
              <Text className="k">归因窗口</Text>
              <Text className="v">点击后 24 小时内下单</Text>
            </View>
            <View className="field">
              <Text className="k">结算周期</Text>
              <Text className="v">确认收货后按联盟账期</Text>
            </View>
          </View>

          <View className="disclosure">
            该商品为推广链接，通过本页跳转成交我们可能获得佣金，不影响你的成交价格与售后权益。
            商品信息、价格、库存均由联盟接口提供，请以跳转后的平台页面为准。
          </View>
        </View>
      </ScrollView>

      <View className="actionbar">
        <View className="icon-col" onClick={toggleFav}>
          <Icon name="heart" tone={saved ? 'orange' : 'muted'} size={20} />
          <Text>{saved ? '已收藏' : '收藏'}</Text>
        </View>
        <View className={`btn warm grow ${buying ? 'disabled' : ''}`} onClick={() => setConfirmOpen(true)}>
          去{platform.label}购买 · 返 ¥{rebate.toFixed(2)}
        </View>
      </View>

      <Sheet
        open={confirmOpen}
        title={`即将前往${platform.label}`}
        onClose={() => setConfirmOpen(false)}
        footer={
          <View className="confirm-footer">
            <View className="btn-row">
              <View className="btn line" onClick={() => setConfirmOpen(false)}>再看看</View>
              <View className="btn primary" onClick={() => goBuy()}>
                {buying ? '正在跳转…' : '继续前往'}
              </View>
            </View>
            <View className="copy-link" onClick={() => (buying ? undefined : goBuy(true))}>
              复制推广链接（备用）
            </View>
          </View>
        }
      >
        <View className="confirm-row">
          <Icon name="external" tone="green" size={15} />
          <Text className="tiny">将优先打开{platform.label}小程序，若无法跳转会自动复制推广链接。</Text>
        </View>
        <View className="confirm-row">
          <Icon name="clock" tone="green" size={15} />
          <Text className="tiny">归因窗口 24 小时，超时下单可能无法获得返利。</Text>
        </View>
        <View className="confirm-row">
          <Icon name="shield" tone="green" size={15} />
          <Text className="tiny">返利为平台佣金分成，不构成价格承诺；退款 / 取消订单佣金将失效。</Text>
        </View>
        <View className="disc mt10">
          继续前往即表示知悉本页为推广链接。返利可在「我的 - 返利中心」查看进度。
        </View>
      </Sheet>
    </View>
  )
}
