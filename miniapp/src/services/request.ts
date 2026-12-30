import Taro from '@tarojs/taro'
import { API_BASE_URL, API_TIMEOUT } from './config'

const TOKEN_KEY = 'yaya_token_v1'
const REFRESH_KEY = 'yaya_refresh_token_v1'

export interface ApiEnvelope<T> {
  code: string
  message: string
  data: T
  traceId: string
}

export class ApiError extends Error {
  code: string
  traceId: string

  constructor(code: string, message: string, traceId = '') {
    super(message)
    this.code = code
    this.traceId = traceId
  }
}

export function getToken(): string {
  try {
    return Taro.getStorageSync(TOKEN_KEY) || ''
  } catch (e) {
    return ''
  }
}

export function setToken(accessToken: string, refreshToken?: string) {
  Taro.setStorageSync(TOKEN_KEY, accessToken)
  if (refreshToken) {
    Taro.setStorageSync(REFRESH_KEY, refreshToken)
  }
}

export function clearToken() {
  try {
    Taro.removeStorageSync(TOKEN_KEY)
    Taro.removeStorageSync(REFRESH_KEY)
  } catch (e) {
    // ignore
  }
}

export function hasToken(): boolean {
  return !!getToken()
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'DELETE'
  data?: Record<string, unknown> | undefined
  /** 是否携带登录态，默认 true */
  auth?: boolean
  /** 附加请求头，如 Idempotency-Key */
  headers?: Record<string, string>
}

/**
 * 统一请求：解包 { code, message, data, traceId }，非 0 抛出 ApiError。
 * 401 时清除本地 token，由页面引导重新登录。
 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', data, auth = true, headers } = options
  const header: Record<string, string> = { 'Content-Type': 'application/json', ...(headers || {}) }
  const token = auth ? getToken() : ''
  if (token) {
    header.Authorization = `Bearer ${token}`
  }

  let response: Taro.request.SuccessCallbackResult<ApiEnvelope<T>>
  try {
    response = await Taro.request<ApiEnvelope<T>>({
      url: `${API_BASE_URL}${path}`,
      method,
      data,
      header,
      timeout: API_TIMEOUT
    })
  } catch (e) {
    throw new ApiError('NETWORK_ERROR', '网络连接失败，请稍后重试')
  }

  const body = response.data
  if (response.statusCode === 401 || (body && body.code === '40101')) {
    clearToken()
    throw new ApiError('40101', '登录已过期，请重新登录')
  }
  if (response.statusCode >= 400 || !body || body.code !== '0') {
    throw new ApiError(body?.code || String(response.statusCode), body?.message || '请求失败', body?.traceId)
  }
  return body.data
}
