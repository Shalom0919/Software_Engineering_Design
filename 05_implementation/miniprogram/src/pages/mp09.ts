import { request, message } from '../api'
import { picture, ResultPage, RecipeCard } from '../recipes'
type Tip = { tipId: number; title: string; summary: string; content?: string }
type Dish = RecipeCard & { image: string }

Page({
  data: {
    keyword: '', applied: '', tag: '', tags: ['快手菜', '家常菜', '下饭菜', '素菜', '汤羹'],
    list: [] as Dish[], total: 0, page: 0, fallback: false,
    tips: [] as Tip[], tipTotal: 0, tipPage: 0, current: null as Tip | null,
    busy: false, error: '', tipError: '',
  },
  async onShow() { await Promise.all([this.search(), this.loadTips(1)]) },
  async onPullDownRefresh() {
    try { await this.onShow() } finally { wx.stopPullDownRefresh() }
  },
  input(e: WechatMiniprogram.Input) { this.setData({ keyword: e.detail.value }) },
  choose(e: WechatMiniprogram.TouchEvent) {
    if (this.data.busy) return
    this.setData({ tag: e.currentTarget.dataset.tag || '' })
    this.search()
  },
  search() { return this.load(1) },
  more() { this.load(this.data.page + 1) },
  async load(page: number) {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      const params = { page, size: 12, keyword: page === 1 ? this.data.keyword.trim() : this.data.applied, tag: this.data.tag }
      let result = await request<ResultPage<RecipeCard>>('/recipe/recipes', 'GET', params)
      const fallback = !result.total && !!(params.keyword || params.tag)
      if (fallback) result = await request<ResultPage<RecipeCard>>('/recipe/recipes', 'GET', { featured: true, page: 1, size: 4 })
      const cards = result.list.map(r => ({ ...r, image: picture(r.coverUrl) }))
      const tags = new Set(this.data.tags)
      for (const card of cards) card.tags?.forEach(t => tags.add(t))
      this.setData({ list: page === 1 ? cards : this.data.list.concat(cards), tags: [...tags], page, total: result.total, fallback, applied: params.keyword })
    } catch (e) { this.setData({ error: message(e) }) }
    finally { this.setData({ busy: false }) }
  },
  moreTips() { this.loadTips(this.data.tipPage + 1) },
  async loadTips(page: number) {
    try {
      const result = await request<ResultPage<Tip>>('/recipe/tips', 'GET', { page, size: 6 })
      this.setData({ tips: page === 1 ? result.list : this.data.tips.concat(result.list), tipTotal: result.total, tipPage: page, tipError: '' })
    } catch (e) { this.setData({ tipError: message(e) }) }
  },
  async read(e: WechatMiniprogram.TouchEvent) {
    try {
      const current = await request<Tip>('/recipe/tips/' + e.currentTarget.dataset.id)
      this.setData({ current })
    } catch (e) { wx.showToast({ title: message(e), icon: 'none' }) }
  },
  close() { this.setData({ current: null }) },
})
