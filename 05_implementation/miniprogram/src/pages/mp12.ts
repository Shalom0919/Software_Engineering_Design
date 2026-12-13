import { request, Profile, Change, requireUser, session, nicknameError, message } from '../api'

const presets = ['香菜', '花生', '海鲜', '牛奶', '坚果', '芒果', '辣椒', '葱姜蒜']
function tags(selected: string[]) {
  return Array.from(new Set([...presets, ...selected])).map((name) => ({ name, active: selected.includes(name) }))
}

Page({
  data: {
    nickname: '',
    householdSize: 2,
    reminderTime: '09:00',
    allergies: [] as string[],
    tags: tags([]),
    custom: '',
    error: '',
    nickError: '',
    customError: '',
    avatar: '',
    ready: false,
    busy: false,
  },
  async onLoad() {
    if (!requireUser()) return
    try {
      const profile = await request<Profile>('/profile')
      this.setData({
        ...profile,
        tags: tags(profile.allergies),
        ready: true,
        error: '',
        avatar: wx.getStorageSync('avatar-' + session().userId) || '',
      })
    } catch (e) {
      this.setData({ error: message(e) })
    }
  },
  avatar(e: Change<{ avatarUrl: string }>) {
    const key = 'avatar-' + session().userId
    const fs = wx.getFileSystemManager()
    fs.saveFile({
      tempFilePath: e.detail.avatarUrl,
      success: ({ savedFilePath }) => {
        const old = this.data.avatar
        wx.setStorageSync(key, savedFilePath)
        this.setData({ avatar: savedFilePath })
        if (old) fs.removeSavedFile({ filePath: old })
      },
      fail: () => this.setData({ error: '头像保存失败，请重试' }),
    })
  },
  nick(e: WechatMiniprogram.Input) {
    const nickname = e.detail.value
    this.setData({ nickname, nickError: nicknameError(nickname.trim()) })
  },
  people(e: Change<number>) {
    this.setData({ householdSize: e.detail })
  },
  time(e: Change<{ value: string }>) {
    this.setData({ reminderTime: e.detail.value })
  },
  edit(e: WechatMiniprogram.Input) {
    this.setData({ custom: e.detail.value, customError: '' })
  },
  toggle(e: WechatMiniprogram.TouchEvent) {
    const tag = e.currentTarget.dataset.tag
    const name = tag || this.data.custom.trim()
    if (!name || name.length > 10 || /[<>]/.test(name))
      return this.setData({ customError: '请输入 1 至 10 字，不能含尖括号' })
    const selected = this.data.allergies
    if (!tag && selected.includes(name)) return this.setData({ customError: '该忌口已添加' })
    const allergies = selected.includes(name) ? selected.filter((v) => v !== name) : [...selected, name]
    if (allergies.length > 20) return this.setData({ customError: '最多选择 20 项' })
    this.setData({ allergies, tags: tags(allergies), custom: tag ? this.data.custom : '', customError: '' })
  },
  async save() {
    const { nickname, householdSize, reminderTime, allergies, custom, busy } = this.data
    if (busy) return
    const nickError = nicknameError(nickname.trim())
    if (nickError) return this.setData({ nickError })
    if (custom.trim()) return this.setData({ customError: '请先添加或清空输入的忌口' })
    this.setData({ busy: true, error: '' })
    try {
      await request('/profile', 'PUT', { nickname: nickname.trim(), householdSize, reminderTime, allergies })
      wx.navigateBack({ success: () => wx.showToast({ title: '偏好已保存' }) })
    } catch (e) {
      this.setData({ error: message(e) })
    } finally {
      this.setData({ busy: false })
    }
  },
})
