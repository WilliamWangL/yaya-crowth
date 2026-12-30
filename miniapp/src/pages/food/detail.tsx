import Taro, { useRouter } from '@tarojs/taro'
import { ScrollView, Text, View } from '@tarojs/components'
import { useEffect, useState } from 'react'
import NavBar from '../../components/NavBar'
import Icon from '../../components/Icon'
import { RECIPES } from '../../mock/data'
import { getState, refreshState, toggleRecipeFavorite } from '../../services/store'
import { recipeDetail } from '../../services/api'
import { toRecipeDetail } from '../../services/adapter'
import type { Recipe } from '../../types'
import './detail.scss'

export default function FoodDetail() {
  const router = useRouter()
  const fallback = RECIPES.find(item => item.id === router.params.id) || RECIPES[0]
  const [recipe, setRecipe] = useState<Recipe>(() => {
    return getState().recipes.find(item => item.id === router.params.id) || fallback
  })
  const [favorites, setFavorites] = useState<string[]>(getState().favorites)
  const saved = favorites.includes(recipe.id)

  useEffect(() => {
    refreshState().then(next => setFavorites(next.favorites))
  }, [])

  useEffect(() => {
    const numericId = Number(recipe.id)
    if (!Number.isFinite(numericId) || String(numericId) !== recipe.id) return
    recipeDetail(numericId)
      .then(dto => setRecipe(toRecipeDetail(dto)))
      .catch(() => {
        // 保留缓存内容，不打断阅读
      })
  }, [recipe.id])

  const toggleFav = async () => {
    try {
      await toggleRecipeFavorite(recipe.id)
      setFavorites(getState().favorites)
    } catch (e) {
      Taro.showToast({ title: (e as Error).message || '收藏失败', icon: 'none' })
    }
  }

  const addDiary = () => {
    Taro.showToast({ title: '已加入今日辅食日记', icon: 'success' })
  }

  return (
    <View className="page">
      <NavBar
        title="食谱详情"
        back
        right={
          <View className="nav-btn" onClick={() => Taro.showToast({ title: '分享功能开发中', icon: 'none' })}>
            <Icon name="share" tone="ink" size={18} />
          </View>
        }
      />

      <ScrollView scrollY className="page-scroll">
        <View className="detail">
          <View className={`hero-thumb t${recipe.tone}`}>
            <Icon name="bowl" tone="green" size={62} />
            {recipe.video ? (
              <View className="play">
                <View className="pb"><Icon name="play" tone="green" size={22} /></View>
              </View>
            ) : null}
            <View className="hero-badge">{recipe.monthMin}M+ 适用</View>
          </View>

          <View className="detail-body">
            <View className="h1">{recipe.title}</View>
            <View className="row gap6 mt8">
              <Text className="tag green">{recipe.monthMin} 月龄起</Text>
              <Text className="tag grey">{recipe.minutes} 分钟</Text>
              {recipe.tags.map(tag => (
                <Text key={tag} className="tag orange">{tag}</Text>
              ))}
            </View>
            <Text className="intro tiny sub">{recipe.intro}</Text>

            {recipe.video ? (
              <View className="video-card">
                <View className="video-thumb">
                  <View className="pb"><Icon name="play" tone="green" size={20} /></View>
                </View>
                <View className="grow">
                  <View className="h3">制作视频 · 1 分 20 秒</View>
                  <Text className="mini-t muted">含处理细节与质地判断，建议 WiFi 环境观看</Text>
                </View>
                <Icon name="chev" tone="muted" size={14} />
              </View>
            ) : null}

            <View className="sec">
              <Text className="h3">食材清单</Text>
              <Text className="mini-t muted">1 人份</Text>
            </View>
            <View className="card ing-card">
              {recipe.ingredients.map(item => (
                <View key={item.name} className="ing">
                  <View className="dot" />
                  <Text className="nm">{item.name}</Text>
                  <Text className="amt">{item.amount}</Text>
                </View>
              ))}
            </View>

            <View className="sec">
              <Text className="h3">做法</Text>
              <Text className="mini-t muted">{recipe.steps.length} 步</Text>
            </View>
            <View className="card step-card">
              {recipe.steps.map((step, index) => (
                <View key={step} className="step">
                  <View className="idx">{index + 1}</View>
                  <Text className="txt">{step}</Text>
                </View>
              ))}
            </View>

            {recipe.tip ? (
              <View className="tip-card">
                <View className="row gap6">
                  <Icon name="leaf" tone="green" size={14} />
                  <Text className="tiny green">小贴士</Text>
                </View>
                <Text className="tiny sub mt6">{recipe.tip}</Text>
              </View>
            ) : null}

            {recipe.allergens.length ? (
              <View className="alert warn mt12">
                <Icon name="info" tone="orange" size={14} />
                <Text>
                  含常见过敏原：{recipe.allergens.join('、')}。首次添加请少量尝试，并在白天观察 3 天，
                  出现皮疹、呕吐、腹泻等情况立即停止并就医。
                </Text>
              </View>
            ) : (
              <View className="alert info mt12">
                <Icon name="leaf" tone="green" size={14} />
                <Text>本食谱不含常见过敏原，但仍需确认宝宝已单独尝试过每一种食材。</Text>
              </View>
            )}

            <View className="review-row">
              <View className="ava sm">营</View>
              <View className="grow">
                <Text className="tiny">营养师审核 · 2026-10-28</Text>
                <Text className="mini-t muted">审核要点：月龄适配、过敏原标注、无功效宣称</Text>
              </View>
              <Text className="tag green">已审核</Text>
            </View>

            <View className="disc mt12">
              食谱为辅食制作参考，不替代医疗建议；1 岁内不加盐、糖与蜂蜜，整粒坚果、果冻等噎呛风险食物请避免。
            </View>
          </View>
        </View>
      </ScrollView>

      <View className="actionbar">
        <View className="icon-col" onClick={toggleFav}>
          <Icon name="heart" tone={saved ? 'orange' : 'muted'} size={20} />
          <Text>{saved ? '已收藏' : '收藏'}</Text>
        </View>
        <View className="btn primary grow" onClick={addDiary}>加入今日辅食日记</View>
      </View>
    </View>
  )
}
