/**
 * 小程序 CI 上传脚本（miniprogram-ci）
 *
 * 环境变量：
 *   WEAPP_APPID             小程序 AppID（必填）
 *   WEAPP_PRIVATE_KEY_PATH  代码上传密钥文件路径（必填，公众平台下载）
 *   WEAPP_VERSION           上传版本号，默认 1.0.0
 *   WEAPP_DESC              版本描述
 *
 * 用法：npm run build:weapp && node scripts/upload.mjs
 * 注意：上传机器 IP 需在公众平台「小程序代码上传」IP 白名单内
 */
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import ci from 'miniprogram-ci'

const rootDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')

const appid = process.env.WEAPP_APPID
const privateKeyPath = process.env.WEAPP_PRIVATE_KEY_PATH
if (!appid || !privateKeyPath) {
  console.error('缺少 WEAPP_APPID 或 WEAPP_PRIVATE_KEY_PATH 环境变量')
  process.exit(1)
}

const project = new ci.Project({
  appid,
  type: 'miniProgram',
  projectPath: rootDir,
  privateKeyPath: path.resolve(rootDir, privateKeyPath),
  ignores: ['node_modules/**/*']
})

const version = process.env.WEAPP_VERSION || '1.0.0'
const desc = process.env.WEAPP_DESC || `CI 上传 ${new Date().toISOString()}`

try {
  const result = await ci.upload({
    project,
    version,
    desc,
    // Taro 产物已编译，无需再转 ES5；压缩交给 CI
    setting: { es6: false, minify: true },
    onProgressUpdate: undefined
  })
  console.log(`上传成功：v${version}`, JSON.stringify(result?.subPackageInfo ?? []))
} catch (err) {
  console.error('上传失败：', err)
  process.exit(1)
}