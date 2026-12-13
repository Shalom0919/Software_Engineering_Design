import { requireUser } from '../api'
Page({
  data: { title: '采购清单' },
  onShow() {
    requireUser()
  },
})
