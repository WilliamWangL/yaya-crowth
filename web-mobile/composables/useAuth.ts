import type { LoginDto, UserDto } from '~/types/api'

const TOKEN_COOKIE = 'yaya_web_token'

/**
 * Web 端登录态：JWT 存在 cookie 里，SSR 与 CSR 都能读到。
 * 演示阶段手机号可留空，后端会回落到演示账号。
 */
export function useAuth() {
  const token = useCookie<string | null>(TOKEN_COOKIE, {
    maxAge: 60 * 60 * 24 * 7,
    sameSite: 'lax',
    path: '/'
  })
  const user = useState<UserDto | null>('auth-user', () => null)
  const pending = useState<boolean>('auth-pending', () => false)

  const isAuthed = computed(() => !!token.value)

  async function login(phone?: string, nickname?: string): Promise<LoginDto> {
    const dto = await apiPost<LoginDto>('/api/v1/auth/web/login', {
      phone: phone || undefined,
      nickname: nickname || undefined
    })
    token.value = dto.accessToken
    user.value = dto.user
    return dto
  }

  /** 拉取当前用户；token 失效时清掉本地登录态 */
  async function fetchMe(force = false): Promise<UserDto | null> {
    if (!token.value) {
      user.value = null
      return null
    }
    if (user.value && !force) return user.value
    pending.value = true
    try {
      user.value = await apiGet<UserDto>('/api/v1/users/me', token.value)
      return user.value
    } catch (error) {
      token.value = null
      user.value = null
      return null
    } finally {
      pending.value = false
    }
  }

  function logout() {
    token.value = null
    user.value = null
  }

  return { token, user, pending, isAuthed, login, fetchMe, logout }
}
