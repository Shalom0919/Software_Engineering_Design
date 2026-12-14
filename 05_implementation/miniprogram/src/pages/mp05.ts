import { request, requireUser, message, Profile } from '../api'
import { picture, RecipeCard, ResultPage } from '../recipes'

type Food = { foodId: number; name: string; quantity: string; unit: string; status: string; expireDate: string; picked: boolean }
type Match = RecipeCard & { hitRate: number; urgentHits: string[]; missing: string[] }
type Card = RecipeCard & { image: string; rate?: number; urgent?: string; lack?: string }

Page({
  data: {
    foods: [] as Food[], cards: [] as Card[], allergies: '', count: 0, expanded: false,
    partial: false, total: 0, page: 0, busy: false, error: '',
  },
  async onShow() {
    if (requireUser()) await this.reload()
  },
  async onPullDownRefresh() {
    try { await this.onShow() } finally { wx.stopPullDownRefresh() }
  },
  async reload() {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      const profile = await request<Profile>('/profile')
      const all: Food[] = []
      for (let page = 1; ; page++) {
        const result = await request<ResultPage<Food>>('/inventory/foods', 'GET', { page, size: 100 })
        all.push(...result.list)
        if (all.length >= result.total || !result.list.length) break
      }
      const selected = new Set(this.data.foods.filter(f => f.picked).map(f => f.foodId))
      const foods = all.filter(f => ['NORMAL', 'NEAR', 'URGENT'].includes(f.status) && Number(f.quantity) > 0)
        .sort((a, b) => a.expireDate.localeCompare(b.expireDate))
        .map(f => ({ ...f, picked: selected.has(f.foodId) }))
      this.setData({ foods, allergies: (profile.allergies || []).join('、') })
      await this.match(1)
    } catch (e) {
      this.setData({ error: message(e), busy: false })
    }
  },
  async match(page: number) {
    const { foods, cards } = this.data
    const foodIds = foods.filter(f => f.picked).map(f => f.foodId)
    this.setData({ count: foodIds.length, busy: true, error: '' })
    try {
      const params = '?page=' + page + '&size=12'
      let list: Card[], total: number, partial = false
      if (foods.length) {
        const result = await request<ResultPage<Match> & { matchMode: string }>('/recipe/match' + params, 'POST', { foodIds })
        total = result.total
        partial = result.matchMode === 'PARTIAL' && !!foodIds.length
        list = result.list.map(r => ({ ...r, image: picture(r.coverUrl), rate: Math.round(r.hitRate * 100),
          urgent: r.urgentHits.join('、'), lack: r.missing.join('、') }))
      } else {
        const result = await request<ResultPage<RecipeCard>>('/recipe/recipes' + params)
        total = result.total
        list = result.list.map(r => ({ ...r, image: picture(r.coverUrl) }))
      }
      this.setData({ cards: page === 1 ? list : cards.concat(list), partial, total, page })
    } catch (e) {
      this.setData({ error: message(e), ...(page === 1 ? { cards: [], total: 0 } : {}) })
    } finally { this.setData({ busy: false }) }
  },
  toggle(e: WechatMiniprogram.TouchEvent) {
    if (this.data.busy) return
    const id = e.currentTarget.dataset.id
    this.setData({ foods: this.data.foods.map(f => ({ ...f, picked: id ? f.foodId === id ? !f.picked : f.picked : false })) })
    this.match(1)
  },
  expand() { this.setData({ expanded: !this.data.expanded }) },
  more() { if (!this.data.busy) this.match(this.data.page + 1) },
})
