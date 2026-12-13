import { request, Security, requireUser, wechatCode, usernameError, passwordError, message, signOut } from '../api'

Page({
  data: {
    security: null as Security | null,
    username: '',
    oldPassword: '',
    newPassword: '',
    error: '',
    focus: '',
    busy: false,
  },
  async onLoad() {
    if (!requireUser()) return
    try {
      this.setData({ security: await request<Security>('/auth/security'), error: '' })
    } catch (e) {
      this.setData({ error: message(e) })
    }
  },
  edit(e: WechatMiniprogram.Input) {
    this.setData({ [e.currentTarget.dataset.key]: e.detail.value, error: '', focus: '' })
  },
  async bindWechat() {
    const { busy, security } = this.data
    if (busy || !security || (security.wechatBound && !security.passwordSet)) return
    this.setData({ busy: true, error: '' })
    try {
      if (
        security.wechatBound &&
        !(
          await wx.showModal({
            title: '确认解绑微信？',
            content: '解绑会清空订阅次数，之后请使用账号密码登录。',
            confirmText: '解绑',
          })
        ).confirm
      )
        return
      const result = security.wechatBound
        ? await request<{ wechatBound: boolean }>('/auth/wechat-binding', 'DELETE')
        : await request<{ wechatBound: boolean }>('/auth/wechat-binding', 'POST', { jsCode: await wechatCode() })
      this.setData({ 'security.wechatBound': result.wechatBound })
      wx.showToast({ title: result.wechatBound ? '已绑定' : '已解绑' })
    } catch (e) {
      this.setData({ error: message(e) })
    } finally {
      this.setData({ busy: false })
    }
  },
  async save() {
    const { busy, security, username, oldPassword, newPassword } = this.data
    if (busy || !security) return
    const error = security.passwordSet ? passwordError(oldPassword, false) : usernameError(username.trim())
    if (error) return this.setData({ error, focus: security.passwordSet ? 'oldPassword' : 'username' })
    if (passwordError(newPassword)) return this.setData({ error: passwordError(newPassword), focus: 'newPassword' })
    this.setData({ busy: true, error: '' })
    try {
      await request(
        '/auth/credentials',
        'PUT',
        security.passwordSet ? { oldPassword, newPassword } : { username: username.trim(), newPassword },
      )
      signOut('密码已保存，请重新登录')
    } catch (e) {
      this.setData({ error: message(e) })
    } finally {
      this.setData({ busy: false })
    }
  },
})
