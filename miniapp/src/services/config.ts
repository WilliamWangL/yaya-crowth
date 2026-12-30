/**
 * 后端服务地址。
 * - 构建时可通过 TARO_APP_API_BASE 环境变量注入（CI 上传体验版使用公网 https 地址）。
 * - H5：默认本机 18090，需后端 CORS 放行（已配置 localhost）。
 * - 微信小程序：开发者工具「详情 - 本地设置」勾选「不校验合法域名」；
 *   正式上线前需在公众平台配置 request 合法域名（https）。
 */
export const API_BASE_URL = process.env.TARO_APP_API_BASE || 'http://localhost:18090'

/** 统一超时时间（毫秒） */
export const API_TIMEOUT = 15000
