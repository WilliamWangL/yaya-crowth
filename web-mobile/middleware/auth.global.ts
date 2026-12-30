/**
 * 需要登录的页面：宝宝档案、成长记录、返利与提现。
 * 用户页（/mine）允许游客浏览，只在操作时引导登录。
 */
const PROTECTED = [/^\/growth(\/|$)/, /^\/rebate(\/|$)/, /^\/baby(\/|$)/]

export default defineNuxtRouteMiddleware(to => {
  if (import.meta.server) return
  if (!PROTECTED.some(pattern => pattern.test(to.path))) return

  const token = useCookie<string | null>('yaya_web_token')
  if (token.value) return

  return navigateTo(`/login?redirect=${encodeURIComponent(to.fullPath)}`, { replace: true })
})
