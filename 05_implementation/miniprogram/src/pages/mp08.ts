import { Change, message, request, requireUser, session } from '../api'

type Advice = { adviceId: number; factor: string; defaultChecked: boolean; status: string }
type Item = {
  itemId: number; ingredientName: string; quantity?: string; unit?: string; buyStatus: string
  recipes: { recipeId: number; title?: string }[]; estimatedDays?: number; shelfDays?: number
  overstock: boolean; shelfHint?: string; advice?: Advice; batch?: number; reduced?: boolean; original?: string; suggested?: string
}
type List = { items: Item[]; householdSize: number }
type Cache = List & { pending: Record<number, boolean> }
const units = ['个', 'g', 'kg', '斤', 'ml', 'L', '颗', '瓶', '盒', '袋', '包', '把']
const key = () => 'shopping:' + session().userId
const empty = (): Cache => ({ items: [], householdSize: 1, pending: {} })
const bought = (items: Item[]) => items.filter(i => !i.batch && i.buyStatus === 'BOUGHT')
const endpoint = '/shopping/items'

function save(list: Cache) {
  wx.setStorageSync(key(), list)
}

Page({
  data: {
    list: empty(), count: 0, busy: false, offline: false, error: '', formError: '',
    name: '', qty: '', unit: '个', units, quick: ['葱', '姜', '生抽', '料酒'],
    editId: 0, editQty: '', editUnit: '', editError: '',
  },
  onHide() { wx.offNetworkStatusChange(this.network) },
  onUnload() { wx.offNetworkStatusChange(this.network) },
  network() {
    if (this.data.offline && session()?.token && getCurrentPages().slice(-1)[0] === this) this.refresh()
  },
  async onShow() {
    wx.onNetworkStatusChange(this.network)
    this.setData({ list: empty(), count: 0, editId: 0, error: '', formError: '', name: '', qty: '' })
    if (!requireUser()) return
    const list = wx.getStorageSync<Cache>(key()) || empty()
    this.setData({ list, count: bought(list.items).length })
    await this.refresh()
  },
  async onPullDownRefresh() {
    try { if (requireUser()) await this.refresh() } finally { wx.stopPullDownRefresh() }
  },
  async refresh() {
    if (this.data.busy || !session()?.token) return
    const user = session().userId
    this.setData({ busy: true, error: '' })
    const { pending, items } = this.data.list
    try {
      const changes = Object.keys(pending).map(id => ({ itemId: +id, checked: pending[+id] }))
      for (let i = 0; i < changes.length; i += 200) {
        await request(endpoint + '/sync-checked', 'POST', { changes: changes.slice(i, i + 200) })
      }
      const data = await request<List>(endpoint)
      if (session()?.userId !== user) return
      const old = new Map(items.map(i => [i.itemId, i]))
      for (const item of data.items) {
        const before = old.get(item.itemId)
        if (before?.batch) item.batch = before.batch
        if (item.advice && item.advice.status !== 'IGNORED' && item.quantity && !item.batch) {
          const same = before?.advice?.adviceId === item.advice.adviceId && before?.quantity === item.quantity
          item.reduced = same ? before?.reduced : false
          item.original = same ? before?.original : undefined
          if (!item.reduced) item.suggested = Math.max(0.01, Number(item.quantity) * Number(item.advice.factor)).toFixed(2)
        }
      }
      const list = { ...data, pending: {} }
      save(list)
      this.setData({ list, offline: false, count: bought(data.items).length })
    } catch (e) {
      this.setData({ offline: true, error: message(e) })
    } finally { this.setData({ busy: false }) }
  },
  async mutate(path: string, method: 'POST' | 'PUT' | 'PATCH' | 'DELETE', body?: object) {
    if (this.data.busy || this.data.offline) return false
    this.setData({ busy: true })
    try {
      await request(path, method, body)
    } catch (e) {
      wx.showToast({ title: message(e), icon: 'none' })
      return false
    } finally { this.setData({ busy: false }) }
    await this.refresh()
    return true
  },
  resize(e: Change<number>) { this.mutate('/profile/household-size', 'PATCH', { householdSize: Number(e.detail) }) },
  input(e: WechatMiniprogram.Input) {
    this.setData({ [e.currentTarget.dataset.field]: e.detail.value, formError: '', editError: '' })
  },
  pick(e: WechatMiniprogram.PickerChange) { this.setData({ [e.currentTarget.dataset.field]: units[Number(e.detail.value)] }) },
  async add(e: WechatMiniprogram.TouchEvent) {
    const quick = e.currentTarget.dataset.quick
    const ingredientName = quick || this.data.name.trim()
    if (!ingredientName) return this.setData({ formError: '请填写食材名' })
    const quantity = quick ? '1' : this.data.qty
    if (quantity && !this.valid(quantity)) return this.setData({ formError: '请输入正数，最多两位小数' })
    const unit = quick ? (['葱', '姜'].includes(quick) ? '把' : '瓶') : this.data.unit
    if (await this.mutate(endpoint, 'POST', { ingredientName, ...(quantity ? { quantity, unit } : {}) })) {
      this.setData({ formError: '', ...(quick ? {} : { name: '', qty: '' }) })
    }
  },
  valid(value: string) { return /^\d+(\.\d{1,2})?$/.test(value) && Number(value) > 0 },
  item(e: WechatMiniprogram.TouchEvent) { return this.data.list.items[e.currentTarget.dataset.index] },
  toggle(e: WechatMiniprogram.TouchEvent) {
    if (this.data.busy) return
    const item = this.item(e)
    if (item.batch) return
    const list = this.data.list
    const checked = item.buyStatus !== 'BOUGHT'
    item.buyStatus = checked ? 'BOUGHT' : 'TO_BUY'
    list.pending[item.itemId] = checked
    save(list)
    this.setData({ list, count: bought(list.items).length })
    if (!this.data.offline) this.refresh()
  },
  edit(e: WechatMiniprogram.TouchEvent) {
    const item = this.item(e)
    this.setData({ editId: item.itemId, editQty: item.quantity || '', editUnit: item.unit || '个', editError: '' })
  },
  close() { this.setData({ editId: 0 }) },
  async update() {
    const { editId, editQty, editUnit } = this.data
    if (!this.valid(editQty)) return this.setData({ editError: '请输入正数，最多两位小数' })
    if (await this.mutate(endpoint + '/' + editId, 'PUT', { quantity: editQty, unit: editUnit })) this.close()
  },
  async reduce(e: WechatMiniprogram.TouchEvent) {
    const item = this.item(e)
    if (!item.advice || !item.quantity || this.data.busy || this.data.offline) return
    const reduced = !item.reduced
    const quantity = (reduced ? item.suggested : item.original) || item.quantity
    this.setData({ busy: true })
    try {
      await request(endpoint + '/' + item.itemId, 'PUT', { quantity, unit: item.unit })
      item.original = reduced ? item.quantity : undefined
      item.reduced = reduced
      item.quantity = quantity
      save(this.data.list)
    } catch (e) { wx.showToast({ title: message(e), icon: 'none' }) }
    finally { this.setData({ busy: false }) }
    await this.refresh()
  },
  async remove(e: WechatMiniprogram.TouchEvent) {
    const item = this.item(e)
    const { confirm } = await wx.showModal({ title: '从清单移除' + item.ingredientName + '？', confirmText: '移除' })
    if (confirm) this.mutate(endpoint + '/' + item.itemId, 'DELETE')
  },
  async cancelRecipe(e: WechatMiniprogram.TouchEvent) {
    const { id, title } = e.currentTarget.dataset
    const { confirm } = await wx.showModal({ title: '取消计划菜谱？', content: '清单将扣除「' + title + '」贡献的待购量。' })
    if (confirm) this.mutate('/shopping/recipes/' + id, 'DELETE')
  },
  async transfer() {
    const { list, busy, offline } = this.data
    const selected = bought(list.items)
    if (!selected.length || busy || offline) return
    this.setData({ busy: true })
    try {
      const { confirm } = await wx.showModal({ title: '转入 ' + selected.length + ' 项已购食材？', content: '将生成预录入批次，复核确认后才会入库。' })
      if (!confirm) return
      const { batchId } = await request<{ batchId: number }>('/shopping/transfer', 'POST', { itemIds: selected.map(i => i.itemId) })
      selected.forEach(item => item.batch = batchId)
      save(list)
      this.setData({ list, count: 0 })
      wx.navigateTo({ url: '/pages/mp04?batchId=' + batchId, fail: () => {
        wx.showModal({ title: '已创建预录入批次 ' + batchId, content: '复核页面暂未开放。批次已保留，无需重复转入。', showCancel: false })
      } })
    } catch (e) { wx.showToast({ title: message(e), icon: 'none' }) }
    finally { this.setData({ busy: false }) }
  },
})
