import type { GrowthRecordDto, PageResult, ProductCardDto, RecipeCardDto, RecipeDetailDto } from '~/types/api'
import { FALLBACK_PRODUCTS, FALLBACK_RECIPES, fallbackProductPage, fallbackRecipePage } from '~/data/fallback'
import { toBaby, toRecord } from '~/utils/adapters'
import { parentsOf, type BabyDtoWithParents } from '~/utils/parent-height'

/** 宝宝视图模型：在通用 Baby 上补充父母身高，供身高参考页使用 */
function mapBaby(dto: BabyDtoWithParents) {
  return { ...toBaby(dto), ...parentsOf(dto) }
}

/** 公开内容：SSR 优先走接口，失败时回落到内置演示数据，保证首屏始终有可抓取正文 */
export async function loadRecipeCards(pageSize = 50): Promise<RecipeCardDto[]> {
  try {
    const page = await apiGet<PageResult<RecipeCardDto>>(`/api/v1/recipes?pageSize=${pageSize}`)
    return page.records?.length ? page.records : fallbackRecipePage(pageSize).records
  } catch (error) {
    return FALLBACK_RECIPES
  }
}

export async function loadProductCards(pageSize = 50): Promise<ProductCardDto[]> {
  try {
    const page = await apiGet<PageResult<ProductCardDto>>(`/api/v1/products?pageSize=${pageSize}`)
    return page.records?.length ? page.records : fallbackProductPage(pageSize).records
  } catch (error) {
    return FALLBACK_PRODUCTS
  }
}

export async function loadRecipeDetail(id: number): Promise<RecipeDetailDto | null> {
  try {
    return await apiGet<RecipeDetailDto>(`/api/v1/recipes/${id}`)
  } catch (error) {
    return FALLBACK_RECIPES.find(item => item.id === id) || null
  }
}

export async function loadProductDetail(id: number): Promise<ProductCardDto | null> {
  try {
    return await apiGet<ProductCardDto>(`/api/v1/products/${id}`)
  } catch (error) {
    return FALLBACK_PRODUCTS.find(item => item.id === id) || null
  }
}

/**
 * 登录后的宝宝档案与成长记录。
 * 用 useState 做全局缓存，页面间切换不重复拉取；游客调用时返回空集合。
 */
export function useSession() {
  const { token, user, fetchMe } = useAuth()

  const babies = useState('session-babies', () => [] as ReturnType<typeof mapBaby>[])
  const records = useState('session-records', () => [] as ReturnType<typeof toRecord>[])
  const currentBabyId = useState('session-baby-id', () => '')
  const loading = useState('session-loading', () => false)
  const loaded = useState('session-loaded', () => false)

  const currentBaby = computed(() => babies.value.find(item => item.id === currentBabyId.value) || babies.value[0])
  const babyRecords = computed(() => records.value.filter(item => item.babyId === currentBaby.value?.id))

  function selectBaby(id: string) {
    currentBabyId.value = id
  }

  async function ensureLoaded(force = false): Promise<void> {
    if (!token.value) {
      loaded.value = false
      return
    }
    if (loaded.value && !force) return
    loading.value = true
    try {
      await fetchMe()
      const list = await apiGet<BabyDtoWithParents[]>('/api/v1/babies', token.value)
      babies.value = (list || []).map(mapBaby)
      if (!babies.value.some(item => item.id === currentBabyId.value)) {
        currentBabyId.value = babies.value[0]?.id || ''
      }
      if (!currentBabyId.value) {
        records.value = []
        loaded.value = true
        return
      }
      const page = await apiGet<PageResult<GrowthRecordDto>>(
        `/api/v1/babies/${currentBabyId.value}/growth-records?page=1&pageSize=100`,
        token.value
      )
      records.value = (page.records || [])
        .map(dto => toRecord(currentBabyId.value, dto))
        .sort((a, b) => (a.date < b.date ? -1 : 1))
      loaded.value = true
    } catch (error) {
      loaded.value = false
    } finally {
      loading.value = false
    }
  }

  return { user, babies, records, currentBabyId, currentBaby, babyRecords, loading, loaded, selectBaby, ensureLoaded }
}
