export const RECIPE_STATUS = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  NEEDS_INFO: { label: '需补充', type: 'danger' },
  PUBLISHED: { label: '已发布', type: 'success' },
  REJECTED: { label: '已驳回', type: 'info' }
}

export const PRODUCT_STATUS = {
  ON_SHELF: { label: '在推', type: 'success' },
  OFF_SHELF: { label: '已下线', type: 'info' },
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  INVALID: { label: '已失效', type: 'danger' }
}

export const ORDER_STATUS = {
  ESTIMATED: { label: '预估中', type: 'info' },
  PENDING: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'primary' },
  SETTLED: { label: '已结算', type: 'success' },
  INVALID: { label: '已失效', type: 'danger' },
  REVERSED: { label: '已冲正', type: 'danger' }
}

export const REBATE_STATUS = {
  ESTIMATED: { label: '预估中', type: 'info' },
  PENDING: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'primary' },
  SETTLED: { label: '已结算', type: 'success' },
  WITHDRAWING: { label: '提现中', type: 'warning' },
  PAID: { label: '已打款', type: 'success' },
  INVALID: { label: '已失效', type: 'danger' },
  REVERSED: { label: '已冲正', type: 'danger' }
}

export const WITHDRAW_STATUS = {
  REVIEWING: { label: '待初审', type: 'warning' },
  REVIEWED: { label: '待复核', type: 'primary' },
  APPROVED: { label: '待打款', type: 'primary' },
  PAID: { label: '已完成', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  FAILED: { label: '打款失败', type: 'danger' }
}

export const STANDARD_STATUS = {
  ENABLED: { label: '已生效', type: 'success' },
  PENDING: { label: '待生效', type: 'warning' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const ADMIN_STATUS = {
  ACTIVE: { label: '启用中', type: 'success' },
  DISABLED: { label: '已停用', type: 'info' }
}

export const STANDARD_INDICATOR = {
  HEIGHT: '身长/身高',
  WEIGHT: '体重',
  HEAD: '头围'
}

export const STANDARD_GENDER = {
  BOY: '男',
  GIRL: '女'
}

export const WITHDRAW_METHOD = {
  WECHAT: '微信零钱',
  ALIPAY: '支付宝',
  BANK: '银行卡'
}

export const DIFFICULTY_LABELS = {
  EASY: '简单',
  MEDIUM: '中等',
  HARD: '较难'
}

export const ACTION_LABELS = {
  ADMIN_LOGIN: '管理员登录',
  FOOD_RECIPE_APPROVE: '食谱通过',
  FOOD_RECIPE_REJECT: '食谱驳回',
  FOOD_RECIPE_NEEDS_INFO: '食谱需补充',
  PRODUCT_CREATE: '新建商品',
  PRODUCT_UPDATE: '编辑商品',
  PRODUCT_STATUS: '商品状态变更',
  ORDER_ATTRIBUTE: '订单人工匹配',
  ORDER_REVERSE: '订单冲正',
  WITHDRAW_FIRST_APPROVE: '提现初审通过',
  WITHDRAW_FIRST_REJECT: '提现初审驳回',
  WITHDRAW_SECOND_APPROVE: '提现复核通过',
  WITHDRAW_SECOND_REJECT: '提现复核驳回',
  WITHDRAW_PAID: '提现打款成功',
  WITHDRAW_PAY_FAIL: '提现打款失败',
  STANDARD_STATUS: '标准状态变更',
  CONFIG_UPDATE: '配置更新',
  ADMIN_CREATE: '新建管理员',
  ADMIN_UPDATE: '编辑管理员',
  ADMIN_STATUS: '管理员状态变更',
  ADMIN_RESET_PWD: '重置管理员密码',
  ADMIN_DELETE: '删除管理员',
  ROLE_CREATE: '新建角色',
  ROLE_UPDATE: '编辑角色',
  ROLE_DELETE: '删除角色'
}

export function actionLabel(action) {
  return ACTION_LABELS[action] || action || '—'
}

export const PLATFORM_LABELS = {
  TAOBAO: '淘宝',
  JD: '京东',
  PDD: '拼多多'
}

export const PLATFORM_TAG = {
  TAOBAO: 'warning',
  JD: 'primary',
  PDD: 'danger'
}

export function statusMeta(map, status) {
  return map[status] || { label: status || '—', type: 'info' }
}

export function money(value) {
  if (value === null || value === undefined || value === '') return '—'
  const number = Number(value)
  if (Number.isNaN(number)) return '—'
  return `¥${number.toFixed(2)}`
}

export function percent(value) {
  if (value === null || value === undefined) return '—'
  return `${Number(value).toFixed(2)}%`
}

export function fmtDateTime(value, withSeconds = false) {
  if (!value) return '—'
  const normalized = String(value).replace(' ', 'T')
  const date = new Date(normalized)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  const base = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
  return withSeconds ? `${base}:${pad(date.getSeconds())}` : base
}

export function fmtShort(value) {
  if (!value) return '—'
  const normalized = String(value).replace(' ', 'T')
  const date = new Date(normalized)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function ageRange(min, max) {
  if (min === null || min === undefined) return '—'
  if (max === null || max === undefined) return `${min} 月起`
  return `${min}–${max} 月`
}

export function downloadCsv(filename, headers, rows) {
  const escape = (cell) => `"${String(cell ?? '').replace(/"/g, '""')}"`
  const lines = [headers.map(escape).join(',')]
  rows.forEach((row) => lines.push(row.map(escape).join(',')))
  const blob = new Blob([`\uFEFF${lines.join('\n')}`], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}
