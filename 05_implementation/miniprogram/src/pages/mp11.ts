import { requireUser } from '../api'
Page({
  data: { title: '月度消费与损耗报告' },
  onShow() {
    requireUser()
  },
})
