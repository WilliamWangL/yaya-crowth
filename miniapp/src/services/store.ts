import Taro from '@tarojs/taro'
import { AppState, Baby, GrowthRecord } from '../types'
import { createInitialState, PRODUCTS, RECIPES } from '../mock/data'
import * as api from './api'
import { toBaby, toProduct, toRebate, toRecipeCard, toRecord, toWallet } from './adapter'
import { clearToken, hasToken, setToken } from './request'

const KEY = 'yaya_state_v1'

let cache: AppState | null = null

/** 兼容旧缓存：补齐新增字段，登录态以本地 token 为准 */
function normalize(raw: AppState): AppState {
  return {
    ...raw,
    authed: hasToken(),
    recipes: raw.recipes && raw.recipes.length ? raw.recipes : RECIPES,
    products: raw.products && raw.products.length ? raw.products : PRODUCTS,
    wallet: raw.wallet || null
  }
}

export function getState(): AppState {
  if (cache) return cache
  try {
    const raw = Taro.getStorageSync(KEY)
    if (raw && typeof raw === 'object') {
      cache = normalize(raw as AppState)
    } else if (typeof raw === 'string' && raw) {
      cache = normalize(JSON.parse(raw) as AppState)
    }
  } catch (e) {
    // 存储损坏时回落到种子数据
  }
  if (!cache) {
    cache = normalize(createInitialState())
    persist()
  }
  return cache
}

function persist() {
  if (!cache) return
  try {
    Taro.setStorageSync(KEY, cache)
  } catch (e) {
    // 忽略写入失败，保证页面可用
  }
}

export function updateState(patch: Partial<AppState>): AppState {
  const next = { ...getState(), ...patch }
  cache = next
  persist()
  return next
}

export function resetState(): AppState {
  cache = normalize(createInitialState())
  persist()
  return cache
}

export function currentBaby(state: AppState = getState()): Baby {
  return state.babies.find(b => b.id === state.currentBabyId) || state.babies[0]
}

export function babyRecords(babyId: string, state: AppState = getState()): GrowthRecord[] {
  return state.records
    .filter(r => r.babyId === babyId)
    .sort((a, b) => (a.date < b.date ? -1 : 1))
}

export function latestRecord(babyId: string, state: AppState = getState()): GrowthRecord | undefined {
  const list = babyRecords(babyId, state)
  return list[list.length - 1]
}

export function addRecord(record: GrowthRecord): AppState {
  const state = getState()
  return updateState({ records: [...state.records, record] })
}

export function toggleFavorite(id: string): boolean {
  const state = getState()
  const exists = state.favorites.includes(id)
  const favorites = exists ? state.favorites.filter(f => f !== id) : [...state.favorites, id]
  updateState({ favorites })
  return !exists
}

export function ensureBabyProfile(profile: Partial<Baby>): AppState {
  const state = getState()
  const baby = currentBaby(state)
  const babies = state.babies.map(b => (b.id === baby.id ? { ...b, ...profile } : b))
  return updateState({ babies })
}

export function isLoggedIn(): boolean {
  return hasToken()
}

/** 登录：小程序取 wx.login code，H5 / 演示环境走 demo code */
export async function login(demoOpenid?: string): Promise<AppState> {
  let code = 'demo'
  // #ifdef MP-WEIXIN
  try {
    const res = await Taro.login()
    code = res.code || 'demo'
  } catch (e) {
    code = 'demo'
  }
  // #endif
  const result = await api.login(code, demoOpenid)
  setToken(result.accessToken, result.refreshToken)
  updateState({ authed: true, nickname: result.user.nickname || getState().nickname })
  try {
    return await syncRemote()
  } catch (e) {
    return getState()
  }
}

export function logout(): AppState {
  clearToken()
  return updateState({ authed: false })
}

let syncing: Promise<AppState> | null = null

/** 拉取服务端全量数据并合并到本地缓存；未登录时直接返回本地状态 */
export function syncRemote(): Promise<AppState> {
  if (!hasToken()) {
    return Promise.resolve(getState())
  }
  if (syncing) return syncing
  syncing = doSync().finally(() => {
    syncing = null
  })
  return syncing
}

async function doSync(): Promise<AppState> {
  const [me, babyDtos, recipePage, productPage, rebatePage, summary, favorites] = await Promise.all([
    api.me(),
    api.listBabies(),
    api.listRecipes(),
    api.listProducts(),
    api.listRebates(),
    api.walletSummary(),
    api.listFavorites('RECIPE')
  ])
  const babies = babyDtos.map(toBaby)
  const state = getState()
  const currentBabyId = babies.some(b => b.id === state.currentBabyId)
    ? state.currentBabyId
    : babies[0]?.id || state.currentBabyId

  const records: GrowthRecord[] = []
  await Promise.all(
    babies.map(async baby => {
      try {
        const page = await api.listGrowthRecords(Number(baby.id), 1, 100)
        records.push(...page.records.map(dto => toRecord(baby.id, dto)))
      } catch (e) {
        // 单个宝宝记录失败不影响其它数据
      }
    })
  )
  records.sort((a, b) => (a.date < b.date ? -1 : 1))

  const wallet = toWallet(summary)
  return updateState({
    authed: true,
    nickname: me.nickname || state.nickname,
    babies: babies.length ? babies : state.babies,
    currentBabyId,
    records: babies.length ? records : state.records,
    favorites: favorites.map(item => String(item.targetId)),
    rebates: rebatePage.records.map(toRebate),
    recipes: recipePage.records.map(toRecipeCard),
    products: productPage.records.map(toProduct),
    wallet,
    withdrawing: wallet.withdrawing,
    syncedAt: Date.now()
  })
}

/** 页面刷新入口：失败时保留本地缓存，不打断浏览 */
export async function refreshState(): Promise<AppState> {
  try {
    return await syncRemote()
  } catch (e) {
    return getState()
  }
}

export interface GrowthInput {
  date: string
  height?: number
  weight?: number
  head?: number
  measure: 'lying' | 'standing'
  note?: string
}

/** 新增成长记录：登录后写服务端，游客仅写本地 */
export async function saveGrowthRecord(babyId: string, input: GrowthInput): Promise<AppState> {
  if (hasToken()) {
    await api.createGrowthRecord(Number(babyId), {
      measuredAt: input.date,
      measurementType: input.measure === 'standing' ? 'STANDING_HEIGHT' : 'LYING_LENGTH',
      heightCm: input.height,
      weightKg: input.weight,
      headCircumferenceCm: input.head,
      remark: input.note,
      source: 'SELF'
    })
    return syncRemote()
  }
  return addRecord({
    id: `g${Date.now()}`,
    babyId,
    date: input.date,
    height: input.height,
    weight: input.weight,
    head: input.head,
    measure: input.measure,
    note: input.note,
    recorder: '妈妈',
    source: 'self'
  })
}

/** 保存宝宝档案：登录后同步服务端，游客仅本地 */
export async function saveBabyProfile(profile: Partial<Baby>): Promise<AppState> {
  if (!hasToken()) {
    return ensureBabyProfile(profile)
  }
  const baby = currentBaby()
  const payload: api.BabyPayload = {
    nickname: profile.name ?? baby.name,
    gender: (profile.gender ?? baby.gender) === 'boy' ? 'BOY' : 'GIRL',
    birthday: profile.birthday ?? baby.birthday,
    birthHeightCm: profile.birthHeight ?? baby.birthHeight,
    birthWeightKg: profile.birthWeight ?? baby.birthWeight,
    fatherHeightCm: profile.fatherHeight === undefined ? (baby.fatherHeight ?? null) : profile.fatherHeight,
    motherHeightCm: profile.motherHeight === undefined ? (baby.motherHeight ?? null) : profile.motherHeight,
    relation: profile.relation ?? baby.relation
  }
  const numericId = Number(baby.id)
  if (Number.isFinite(numericId) && String(numericId) === baby.id) {
    await api.updateBaby(numericId, payload)
  } else {
    await api.createBaby(payload)
  }
  return syncRemote()
}

/** 收藏切换：登录后写服务端，游客仅本地 */
export async function toggleRecipeFavorite(recipeId: string): Promise<boolean> {
  const state = getState()
  const exists = state.favorites.includes(recipeId)
  if (hasToken()) {
    const numericId = Number(recipeId)
    if (Number.isFinite(numericId)) {
      if (exists) {
        await api.removeFavorite('RECIPE', numericId)
      } else {
        await api.addFavorite('RECIPE', numericId)
      }
    }
  }
  const favorites = exists ? state.favorites.filter(f => f !== recipeId) : [...state.favorites, recipeId]
  updateState({ favorites })
  return !exists
}

/** 提交提现：自动生成幂等键，成功后刷新钱包 */
export async function submitWithdrawal(amount: number): Promise<string> {
  const key = `wd-${Date.now()}-${Math.floor(Math.random() * 1_000_000)}`
  const result = await api.createWithdrawal(amount, key)
  await syncRemote()
  return result.withdrawalNo
}
