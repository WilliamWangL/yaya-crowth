import { clearSession, session } from './store'

const BASE = '/api/v1'

export class ApiError extends Error {
  constructor(code, message) {
    super(message)
    this.code = code
  }
}

function buildQuery(params) {
  if (!params) return ''
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.append(key, value)
    }
  })
  const query = search.toString()
  return query ? `?${query}` : ''
}

async function request(path, { method = 'GET', body, params } = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (session.token) {
    headers.Authorization = `Bearer ${session.token}`
  }
  let response
  try {
    response = await fetch(BASE + path + buildQuery(params), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch (e) {
    throw new ApiError('NETWORK', '无法连接服务，请确认后端已启动')
  }
  const payload = await response.json().catch(() => ({}))
  if (response.status === 401) {
    clearSession()
    if (window.location.pathname !== '/login') {
      window.location.href = '/login'
    }
    throw new ApiError(payload.code || '40101', payload.message || '登录已过期，请重新登录')
  }
  if (!response.ok || payload.code !== '0') {
    throw new ApiError(payload.code || String(response.status), payload.message || '请求失败')
  }
  return payload.data
}

export const api = {
  login: (username, password) => request('/admin/auth/login', {
    method: 'POST', body: { username, password }
  }),
  me: () => request('/admin/auth/me'),

  dashboard: () => request('/admin/dashboard'),

  recipes: (params) => request('/admin/recipes', { params }),
  recipe: (id) => request(`/admin/recipes/${id}`),
  reviewRecipe: (id, action, comment) => request(`/admin/recipes/${id}/review`, {
    method: 'POST', body: { action, comment }
  }),
  batchApprove: (ids) => request('/admin/recipes/batch-approve', {
    method: 'POST', body: { ids }
  }),

  products: (params) => request('/admin/products', { params }),
  platforms: () => request('/admin/platforms'),
  createProduct: (body) => request('/admin/products', { method: 'POST', body }),
  updateProduct: (id, body) => request(`/admin/products/${id}`, { method: 'PUT', body }),
  updateProductStatus: (id, status) => request(`/admin/products/${id}/status`, {
    method: 'PATCH', body: { status }
  }),

  orders: (params) => request('/admin/affiliate-orders', { params }),
  attributeOrder: (id, userId, amount) => request(`/admin/affiliate-orders/${id}/attribute`, {
    method: 'POST', body: { userId, amount }
  }),
  reverseOrder: (id, reason) => request(`/admin/affiliate-orders/${id}/reverse`, {
    method: 'POST', body: { reason }
  }),
  rebates: (params) => request('/admin/rebates', { params }),
  rebateSummary: () => request('/admin/rebates/summary'),

  withdrawals: (params) => request('/admin/withdrawals', { params }),
  firstReview: (id, approve, comment) => request(`/admin/withdrawals/${id}/first-review`, {
    method: 'POST', body: { approve, comment }
  }),
  secondReview: (id, approve, comment) => request(`/admin/withdrawals/${id}/second-review`, {
    method: 'POST', body: { approve, comment }
  }),
  payout: (id, success, remark) => request(`/admin/withdrawals/${id}/payout`, {
    method: 'POST', body: { success, remark }
  }),

  standards: () => request('/admin/standards'),
  updateStandardStatus: (id, status) => request(`/admin/standards/${id}`, {
    method: 'PATCH', body: { status }
  }),
  configs: () => request('/admin/configs'),
  updateConfig: (key, value) => request(`/admin/configs/${encodeURIComponent(key)}`, {
    method: 'PUT', body: { value }
  }),
  auditLogs: (params) => request('/admin/audit-logs', { params }),

  admins: (params) => request('/admin/admins', { params }),
  createAdmin: (body) => request('/admin/admins', { method: 'POST', body }),
  updateAdmin: (id, body) => request(`/admin/admins/${id}`, { method: 'PUT', body }),
  updateAdminStatus: (id, status) => request(`/admin/admins/${id}/status`, {
    method: 'PATCH', body: { status }
  }),
  resetAdminPassword: (id, password) => request(`/admin/admins/${id}/reset-password`, {
    method: 'POST', body: { password }
  }),
  deleteAdmin: (id) => request(`/admin/admins/${id}`, { method: 'DELETE' }),

  roles: () => request('/admin/roles'),
  createRole: (body) => request('/admin/roles', { method: 'POST', body }),
  updateRole: (id, body) => request(`/admin/roles/${id}`, { method: 'PUT', body }),
  deleteRole: (id) => request(`/admin/roles/${id}`, { method: 'DELETE' }),
  permissions: () => request('/admin/permissions')
}
