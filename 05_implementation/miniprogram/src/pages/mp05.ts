import { requireUser } from '../api'
Page({
  data: { title: '今晚吃什么' },
  onShow() {
    requireUser()
  },
})
