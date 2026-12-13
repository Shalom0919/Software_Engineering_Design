import { ref } from 'vue'
import { ElMessage } from 'element-plus'

export type Admin = { token: string; username: string; userId: number; role: 'SYSTEM_ADMIN' | 'CONTENT_ADMIN' }
export const admin = ref<Admin | null>(JSON.parse(sessionStorage.getItem('admin') || 'null'))
export function setAdmin(value: Admin | null) {
  admin.value = value
  if (value) sessionStorage.setItem('admin', JSON.stringify(value))
  else sessionStorage.removeItem('admin')
}

export async function api<T>(path: string, method = 'GET', body?: object): Promise<T> {
  const token = admin.value?.token
  const response = await fetch('/api/v1' + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: JSON.stringify(body),
  }).catch(() => {
    throw new Error('网络连接失败，请重试')
  })
  const result = await response.json().catch(() => null)
  if (result?.code === 0) return result.data
  if (token && token === admin.value?.token && [20001, 20004].includes(result?.code)) setAdmin(null)
  throw new Error(
    result?.code === 10500
      ? '系统异常，请稍后重试。编号 ' + result.traceId
      : result?.code
        ? result.message
        : '服务暂时不可用，请重试',
  )
}

export const sys = '/admin/sysadmin/'
export const time = (v?: string) => (v ? v.slice(0, 19).replace('T', ' ') : '—')
export function error(e: unknown) {
  ElMessage.error(e instanceof Error ? e.message : '操作失败，请重试')
}
export function query(values: Record<string, string | number | undefined>) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(values)) {
    if (value !== undefined && String(value).trim()) params.set(key, String(value).trim())
  }
  return '?' + params.toString()
}
