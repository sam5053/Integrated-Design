import { readFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'

const projectRoot = fileURLToPath(new URL('../', import.meta.url))
const envPath = fileURLToPath(new URL('../.env.local', import.meta.url))
const envText = await readFile(envPath, 'utf8').catch(() => '')
const fileEnv = Object.fromEntries(
  envText
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line && !line.startsWith('#') && line.includes('='))
    .map((line) => {
      const index = line.indexOf('=')
      return [line.slice(0, index).trim(), line.slice(index + 1).trim()]
    }),
)

const baseUrl = (
  process.env.VITE_API_BASE_URL ||
  fileEnv.VITE_API_BASE_URL ||
  ''
).replace(/\/$/, '')

if (!baseUrl) {
  throw new Error(`未配置 VITE_API_BASE_URL: ${envPath}`)
}

const account = process.env.CHECK_ACCOUNT || 'connectivity_probe'
const password = process.env.CHECK_PASSWORD || '123456'

const response = await fetch(`${baseUrl}/api/auth/login`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json; charset=UTF-8',
  },
  body: JSON.stringify({
    account,
    password,
    requestedRole: 'BORROWER',
  }),
  signal: AbortSignal.timeout(10_000),
})
const body = await response.text()

if (response.status >= 500) {
  throw new Error(`后端返回 HTTP ${response.status}: ${body}`)
}

console.log(`后端连接成功：${baseUrl}`)
console.log(`POST /api/auth/login -> HTTP ${response.status}`)
console.log(body)
console.log(`项目目录：${projectRoot}`)
