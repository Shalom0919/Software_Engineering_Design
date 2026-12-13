import { request, Profile, Security, Change, requireUser, session, signOut, message } from '../api'

Page({
  data: {
    profile: null as Profile | null,
    security: null as Security | null,
    initial: '',
    avatar: '',
    allergies: '',
    total: 0,
    remainingCount: 0,
    templateId: '',
    busy: false,
    error: '',
  },
  async onShow() {
    if (!requireUser()) return
    this.setData({ error: '' })
    try {
      const [profile, security, subscription, inventory] = await Promise.all([
        request<Profile>('/profile'),
        request<Security>('/auth/security'),
        request<{ templateId: string; remainingCount: number }>('/notify/subscriptions'),
        request<{ totalCount: number }>('/inventory/overview'),
      ])
      this.setData({
        profile,
        security,
        ...subscription,
        total: inventory.totalCount,
        allergies: profile.allergies.join('、'),
        initial: Array.from(profile.nickname)[0],
        avatar: wx.getStorageSync('avatar-' + session().userId) || '',
      })
    } catch (e) {
      this.setData({ error: message(e) })
    }
  },
  async change(e: Change<number>) {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      const result = await request<{ householdSize: number }>('/profile/household-size', 'PATCH', {
        householdSize: e.detail,
      })
      this.setData({ 'profile.householdSize': result.householdSize })
    } catch (err) {
      this.setData({ error: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },
  async grant() {
    const { security, templateId, busy } = this.data
    if (busy) return
    if (!security?.wechatBound) {
      const { confirm } = await wx.showModal({
        title: '请先绑定微信',
        content: '绑定后可授权临期提醒。',
        confirmText: '去绑定',
      })
      if (confirm) wx.navigateTo({ url: '/pages/mp13' })
      return
    }
    this.setData({ busy: true, error: '' })
    try {
      const choice = await wx.requestSubscribeMessage({ tmplIds: [templateId] })
      const accepted = choice[templateId] === 'accept'
      const result = await request<{ remainingCount: number }>('/notify/subscriptions', 'POST', {
        templateId,
        accepted,
        requestId: 'grant-' + Date.now(),
      })
      this.setData({ remainingCount: result.remainingCount })
      wx.showToast({ title: accepted ? '已授权一次' : '未授权，仍有站内提醒', icon: 'none' })
    } catch (e) {
      this.setData({ error: e instanceof Error ? e.message : '微信授权未完成，仍可查看站内提醒' })
    } finally {
      this.setData({ busy: false })
    }
  },
  async logout() {
    if (this.data.busy || !(await wx.showModal({ title: '退出当前账号？', confirmText: '退出' })).confirm) return
    this.setData({ busy: true })
    try {
      await request('/auth/logout', 'POST')
      signOut()
    } catch (e) {
      this.setData({ busy: false, error: message(e) })
    }
  },
})
