import { requireUser } from '../api'
Page({
  data: { title: '我的冰箱' },
  onShow() {
    requireUser()
  },
})
