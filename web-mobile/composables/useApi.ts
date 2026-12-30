import type { Envelope } from '~/types/api'

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'DELETE'
  body?: Record<string, unknown>
  token?: string | null
  headers?: Record<string, string>
  timeout?: number
}

export function apiBase(): string {
  const config = useRuntimeConfig()
  return process.server ? String(config.apiBaseServer) : String(config.public.apiBase)
}

/** 统一请求：解包 { code, message, data }，非 0 抛错，401 清理登录态 */
export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, token, headers, timeout = 12000 } = options
  const requestHeaders: Record<string, string> = {
    Accept: 'application/json',
    ...(headers || {})
  }
  if (body) requestHeaders['Content-Type'] = 'application/json'
  if (token) requestHeaders.Authorization = `Bearer ${token}`

  let response: Envelope<T>
  try {
    response = await $fetch<Envelope<T>>(`${apiBase()}${path}`, {
      method,
      body,
      headers: requestHeaders,
      timeout
    })
  } catch (error: unknown) {
    const err = error as { statusCode?: number, data?: Envelope<T>, message?: string }
    if (err?.statusCode === 401 || err?.data?.code === '40101') {
      if (import.meta.client) {
        useCookie<string | null>('yaya_web_token').value = null
      }
      throw new Error('登录已过期，请重新登录')
    }
    throw new Error(err?.data?.message || '网络连接失败，请稍后重试')
  }

  if (!response || response.code !== '0') {
    throw new Error(response?.message || '请求失败')
  }
  return response.data
}

export function apiGet<T>(path: string, token?: string | null): Promise<T> {
  return apiRequest<T>(path, { token })
}

export function apiPost<T>(path: string, body: Record<string, unknown> = {},
                           options: Omit<RequestOptions, 'method' | 'body'> = {}): Promise<T> {
  return apiRequest<T>(path, { ...options, method: 'POST', body })
}
