const base = 'http://127.0.0.1:8080/api/v1'
export type Session = { token: string; userId: number; newAccount?: boolean; needSetPassword?: boolean }
export type Profile = { nickname: string; householdSize: number; allergies: string[]; reminderTime: string }
export type Security = { username: string | null; passwordSet: boolean; wechatBound: boolean }
export type Change<T> = { detail: T }
export const session = () => wx.getStorageSync<Session>('session')
export function signOut(message = '') {
  wx.removeStorageSync('session')
  wx.reLaunch({
    url: '/pages/mp01',
    success: () => {
      if (message) wx.showToast({ title: message, icon: 'none' })
    },
  })
}

export function requireUser() {
  if (session()?.token) return true
  wx.showModal({
    title: '请先登录普通账号后使用',
    confirmText: '去登录',
    cancelText: '继续逛逛',
    success: (r) => (r.confirm ? signOut() : wx.switchTab({ url: '/pages/mp09' })),
  })
  return false
}

export function request<T>(path: string, method: 'GET' | 'POST' | 'PUT' | 'DELETE' | 'PATCH' = 'GET', data?: object) {
  const token = session()?.token
  return new Promise<T>((resolve, reject) => {
    wx.request<{ code: number; message: string; data: T; traceId: string }>({
      url: base + path + (method === 'PATCH' ? '?_method=PATCH' : ''),
      method: method === 'PATCH' ? 'POST' : method,
      data,
      header: token ? { Authorization: 'Bearer ' + token } : {},
      success({ data: result }) {
        if (result?.code === 0) return resolve(result.data)
        const message =
          result?.code === 20004
            ? '账号已封禁，请联系管理员'
            : result?.code === 10500
              ? '服务异常，请稍后重试。编号 ' + result.traceId
              : result?.code
                ? result.message
                : '服务暂不可用，请稍后再试'
        if (token && token === session()?.token && [20001, 20004].includes(result?.code)) signOut(message)
        reject(Object.assign(new Error(message), { code: result?.code }))
      },
      fail: () => reject(new Error('网络连接失败，请检查网络后重试')),
    })
  })
}

export async function wechatCode() {
  try {
    const { code } = await wx.login({ timeout: 3000 })
    if (code) return code
  } catch {
    /* 微信未返回凭证 */
  }
  throw new Error('微信认证失败，请重试或使用账号密码')
}

export const usernameError = (v: string) =>
  /^[A-Za-z0-9_]{4,16}$/.test(v) ? '' : '用户名应为 4 至 16 位字母、数字或下划线'
export const passwordError = (v: string, strong = true) =>
  v.length < 8 || v.length > 20
    ? '密码应为 8 至 20 位'
    : strong && !/^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])/.test(v)
      ? '密码须包含大写字母、小写字母和数字'
      : ''
export const nicknameError = (v: string) =>
  v.length < 2 || v.length > 12 || /[<>]/.test(v) ? '昵称须为 2 至 12 字，不能含尖括号' : ''
export const message = (e: unknown) => (e instanceof Error ? e.message : '操作失败，请重试')
