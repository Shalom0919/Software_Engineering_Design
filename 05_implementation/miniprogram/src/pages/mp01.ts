import { request, session, Session, wechatCode, usernameError, passwordError, nicknameError, message } from '../api'

Page({
  data: {
    mode: 'wechat',
    username: '',
    password: '',
    nickname: '',
    busy: false,
    error: '',
    focus: '',
    countdown: 0,
    step: 0,
    size: 2,
    originalSize: 2,
  },
  timer: 0,
  async onLoad() {
    if (!session()?.token) return
    try {
      await request('/auth/security')
      this.home()
    } catch (e) {
      if (session()?.token) this.setData({ error: message(e) })
    }
  },
  onUnload() {
    clearInterval(this.timer)
  },
  changeMode(e: WechatMiniprogram.TouchEvent) {
    if (this.data.busy) return
    this.setData({ mode: e.currentTarget.dataset.mode, password: '', error: '', focus: '' })
  },
  edit(e: WechatMiniprogram.Input) {
    const key = e.currentTarget.dataset.key
    if (key === 'username') clearInterval(this.timer)
    this.setData({ [key]: e.detail.value, error: '', focus: '', ...(key === 'username' ? { countdown: 0 } : {}) })
  },
  locked(text: string) {
    const match = text.match(/(\d\d):(\d\d)/)
    if (!match) return
    const now = Date.now()
    const shanghai = new Date(now + 8 * 3600000)
    let until = shanghai.setUTCHours(+match[1], +match[2], 0, 0) - 8 * 3600000
    if (until < now - 12 * 3600000) until += 86400000
    const tick = () => {
      const countdown = Math.max(0, Math.ceil((until - Date.now()) / 1000))
      this.setData({ countdown })
      if (!countdown) clearInterval(this.timer)
    }
    this.timer = setInterval(tick, 1000)
    tick()
  },
  async submit() {
    const { mode, password, busy, countdown } = this.data
    if (busy || (mode === 'login' && countdown)) return
    const username = this.data.username.trim(),
      nickname = this.data.nickname.trim()
    const register = mode === 'register'
    if (mode !== 'wechat') {
      const fields = {
        username: usernameError(username),
        password: passwordError(password, register),
        nickname: register && nickname ? nicknameError(nickname) : '',
      }
      const bad = Object.entries(fields).find(([, error]) => error)
      if (bad) return this.setData({ focus: bad[0], error: bad[1] })
    }
    this.setData({ busy: true, error: '' })
    try {
      const result =
        mode === 'wechat'
          ? await request<Session>('/auth/wechat-login', 'POST', { jsCode: await wechatCode() })
          : await request<Session>('/auth/' + mode, 'POST', {
              username,
              password,
              ...(register && nickname ? { nickname } : {}),
            })
      wx.setStorageSync('session', { token: result.token, userId: result.userId })
      this.setData({ password: '' })
      if (result.newAccount && result.needSetPassword) {
        const choice = await wx.showModal({
          title: '补设账号密码？',
          content: '微信登录不可用时也能登录。稍后可在“我的”中设置。',
          confirmText: '去设置',
          cancelText: '跳过',
        })
        if (choice.confirm) {
          wx.switchTab({ url: '/pages/mp10', success: () => wx.navigateTo({ url: '/pages/mp13' }) })
          return
        }
      }
      if (wx.getStorageSync('onboardingDone')) return this.home()
      const profile = await request<{ householdSize: number }>('/profile').catch(() => null)
      if (!profile) {
        if (session()?.token) this.home()
        return
      }
      this.setData({ step: 1, size: profile.householdSize, originalSize: profile.householdSize })
    } catch (e) {
      const code = (e as { code?: number }).code
      if (code === 20003) this.locked(message(e))
      this.setData({ error: code === 90001 ? '微信服务暂不可用，请稍后重试或改用账号密码登录' : message(e) })
    } finally {
      this.setData({ busy: false })
    }
  },
  people(e: { detail: number }) {
    this.setData({ size: e.detail })
  },
  async next() {
    if (this.data.busy) return
    if (this.data.step === 3) return this.finish()
    if (this.data.step === 1 && this.data.size !== this.data.originalSize) {
      this.setData({ busy: true })
      try {
        await request('/profile/household-size', 'PATCH', { householdSize: this.data.size })
      } catch (e) {
        return this.setData({ error: message(e) })
      } finally {
        this.setData({ busy: false })
      }
    }
    this.setData({ step: this.data.step + 1, error: '' })
  },
  finish() {
    wx.setStorageSync('onboardingDone', true)
    this.home()
  },
  home() {
    wx.switchTab({ url: '/pages/mp02' })
  },
})
