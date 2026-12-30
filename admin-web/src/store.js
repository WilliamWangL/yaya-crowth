import { reactive } from 'vue'

const TOKEN_KEY = 'yaya_admin_token'
const ADMIN_KEY = 'yaya_admin_profile'

function readAdmin() {
  try {
    return JSON.parse(localStorage.getItem(ADMIN_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const session = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  admin: readAdmin()
})

export function isLoggedIn() {
  return Boolean(session.token)
}

export function setSession(token, admin) {
  session.token = token
  session.admin = admin
  localStorage.setItem(TOKEN_KEY, token)
  localStorage.setItem(ADMIN_KEY, JSON.stringify(admin || null))
}

export function clearSession() {
  session.token = ''
  session.admin = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(ADMIN_KEY)
}

export const ROLE_LABELS = {
  SUPER_ADMIN: '超级管理员',
  CONTENT: '内容运营',
  OPS: '订单运营',
  FINANCE: '财务审核'
}

/** 模块权限判定：登录态自带 permissions，超管或 * 放行 */
export function hasPerm(perm) {
  const admin = session.admin
  if (!admin) return false
  if (admin.role === 'SUPER_ADMIN') return true
  const list = admin.permissions || []
  return list.includes('*') || list.includes(perm)
}

export function roleLabel(admin) {
  if (!admin) return ''
  return admin.roleName || ROLE_LABELS[admin.role] || admin.role || ''
}
