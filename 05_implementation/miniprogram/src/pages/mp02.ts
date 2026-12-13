import { request, Profile, Change, requireUser, message } from '../api'

type StorageZone = 'FRIDGE' | 'FREEZER' | 'AMBIENT'
type FoodStatus = 'NORMAL' | 'NEAR' | 'URGENT' | 'OVERDUE'
type FilterKey = 'ALL' | 'FRIDGE' | 'FREEZER' | 'AMBIENT' | 'SEASONING' | 'OVERDUE'

type FoodItem = {
  foodId: number
  name: string
  category: string
  storageZone: StorageZone
  quantity: string
  initialQuantity: string
  unit: string
  price: string
  purchaseDate: string
  expireDate: string
  status: FoodStatus
  remainingDays: number
  overdueDays: number
}

type FoodDisplay = FoodItem & {
  zoneLabel: string
  categoryLabel: string
  statusText: string
  isSeasoning: boolean
  batteryBars: number
  batteryLabel: string
  qtyText: string
}

type Overview = {
  totalCount: number
  fridgeCount: number
  freezerCount: number
  ambientCount: number
  nearCount: number
  urgentCount: number
  overdueCount: number
  staleSeasoningCount: number
}

type ExpirySummary = {
  nearCount: number
  urgentCount: number
  overdueCount: number
  unreadExpiryNotice: boolean
}

type Notice = { id: number; title: string; content: string; read: boolean; createdAt: string }
type FlowView = { logId?: number; foodId: number; remainingQuantity: string; wasteAmount?: string; status: string }

const ZONES: Record<StorageZone, string> = { FRIDGE: '冷藏', FREEZER: '冷冻', AMBIENT: '常温' }
const CATEGORIES: Record<string, string> = {
  VEGETABLE: '蔬菜',
  FRUIT: '水果',
  MEAT: '肉禽',
  SEAFOOD: '水产海鲜',
  EGG_DAIRY: '蛋奶',
  SOY: '豆制品',
  STAPLE: '主食谷物',
  SEASONING: '调味干货',
  SNACK_DRINK: '零食饮品',
  OTHER_FOOD: '其他食材',
}
const MASS_UNITS = ['g', 'kg', '斤']
const VOL_UNITS = ['ml', 'L']
const FILTERS: { key: FilterKey; label: string }[] = [
  { key: 'ALL', label: '全部' },
  { key: 'FRIDGE', label: '冷藏' },
  { key: 'FREEZER', label: '冷冻' },
  { key: 'AMBIENT', label: '常温' },
  { key: 'SEASONING', label: '调料' },
  { key: 'OVERDUE', label: '超期' },
]
const LEVELS = [
  { key: 'FULL', label: '充足' },
  { key: 'HALF', label: '约剩一半' },
  { key: 'LOW', label: '快没了' },
  { key: 'EMPTY', label: '已用完' },
]

function formatNum(raw: string) {
  const n = Number(raw)
  if (!Number.isFinite(n)) return raw
  return Number.isInteger(n) ? String(n) : String(Number(n.toFixed(2)))
}

function toDisplay(item: FoodItem): FoodDisplay {
  const isSeasoning = item.category === 'SEASONING'
  const qty = Number(item.quantity) || 0
  const init = Number(item.initialQuantity) || 1
  const ratio = init > 0 ? qty / init : 0
  const batteryBars = ratio <= 0 ? 0 : ratio <= 0.33 ? 1 : ratio <= 0.66 ? 2 : 3
  const batteryLabel = batteryBars === 3 ? '充足' : batteryBars === 2 ? '约剩一半' : batteryBars === 1 ? '快没了' : '已用完'
  let statusText = `剩 ${item.remainingDays} 天`
  if (item.status === 'OVERDUE') statusText = `超期 ${item.overdueDays || Math.abs(item.remainingDays)} 天`
  else if (item.remainingDays === 0) statusText = '今日到期'
  return {
    ...item,
    zoneLabel: ZONES[item.storageZone] || item.storageZone,
    categoryLabel: CATEGORIES[item.category] || item.category,
    statusText,
    isSeasoning,
    batteryBars,
    batteryLabel,
    qtyText: `${formatNum(item.quantity)} ${item.unit}`,
  }
}

function consumeUnitsOf(unit: string) {
  if (MASS_UNITS.includes(unit)) return { units: MASS_UNITS, defaultUnit: 'g' }
  if (VOL_UNITS.includes(unit)) return { units: VOL_UNITS, defaultUnit: 'ml' }
  return { units: [unit], defaultUnit: unit }
}

function toBase(qty: number, unit: string) {
  if (unit === 'kg' || unit === 'L') return qty * 1000
  if (unit === '斤') return qty * 500
  return qty
}

function fromBase(base: number, targetUnit: string) {
  if (targetUnit === 'kg' || targetUnit === 'L') return base / 1000
  if (targetUnit === '斤') return base / 500
  return base
}

function quickPresets(item: FoodDisplay, unit: string) {
  const remain = Number(item.quantity) || 0
  const inTarget = fromBase(toBase(remain, item.unit), unit)
  if (unit === 'g' || unit === 'ml') {
    const fixed = [100, 200, 500].filter((v) => v < inTarget)
    const list = fixed.map((v) => ({ label: `${v}${unit}`, value: String(v) }))
    if (inTarget > 0) list.push({ label: '一半', value: formatNum(String(inTarget / 2)) })
    return list
  }
  return [
    { label: '1/4', value: formatNum(String(inTarget * 0.25)) },
    { label: '一半', value: formatNum(String(inTarget * 0.5)) },
    { label: '3/4', value: formatNum(String(inTarget * 0.75)) },
  ].filter((p) => Number(p.value) > 0)
}

Page({
  data: {
    filters: FILTERS,
    levels: LEVELS,
    zoneOptions: [
      { key: 'FRIDGE', label: '冷藏' },
      { key: 'FREEZER', label: '冷冻' },
      { key: 'AMBIENT', label: '常温' },
    ],
    profile: null as Profile | null,
    overview: null as Overview | null,
    summary: null as ExpirySummary | null,
    filter: 'ALL' as FilterKey,
    keyword: '',
    overdueList: [] as FoodDisplay[],
    activeList: [] as FoodDisplay[],
    totalLoaded: 0,
    unreadCount: 0,
    notices: [] as Notice[],
    showNotices: false,
    selected: null as FoodDisplay | null,
    editing: false,
    editName: '',
    editZone: 'FRIDGE' as StorageZone,
    editExpireDate: '',
    editPrice: '',
    consumeQty: '',
    consumeUnit: 'g',
    consumeUnits: [] as string[],
    presets: [] as { label: string; value: string }[],
    sheetError: '',
    undo: null as { logId: number; label: string } | null,
    busy: false,
    error: '',
  },

  async onShow() {
    if (!requireUser()) return
    await this.loadAll()
  },

  async loadAll() {
    this.setData({ error: '' })
    try {
      const [profile, overview, summary, noticePage] = await Promise.all([
        request<Profile>('/profile'),
        request<Overview>('/inventory/overview'),
        request<ExpirySummary>('/expiry/summary'),
        request<{ list: Notice[]; unreadCount: number }>('/notify/notifications', 'GET', { page: 1, size: 20 }),
      ])
      this.setData({
        profile,
        overview,
        summary,
        notices: noticePage.list,
        unreadCount: noticePage.unreadCount,
      })
      await this.loadFoods()
    } catch (e) {
      this.setData({ error: message(e) })
    }
  },

  async loadFoods() {
    const { filter, keyword } = this.data
    const params: Record<string, string | number> = { page: 1, size: 100 }
    if (filter === 'FRIDGE' || filter === 'FREEZER' || filter === 'AMBIENT') params.storageZone = filter
    else if (filter === 'SEASONING') params.category = 'SEASONING'
    else if (filter === 'OVERDUE') params.status = 'OVERDUE'
    if (keyword.trim()) params.keyword = keyword.trim()

    const page = await request<{ list: FoodItem[]; total: number }>('/inventory/foods', 'GET', params)
    const items = page.list.map(toDisplay)
    if (filter === 'ALL' && !keyword.trim()) {
      this.setData({
        overdueList: items.filter((i) => i.status === 'OVERDUE'),
        activeList: items.filter((i) => i.status !== 'OVERDUE'),
        totalLoaded: items.length,
      })
    } else {
      this.setData({ overdueList: [], activeList: items, totalLoaded: items.length })
    }
  },

  async changePeople(e: Change<number>) {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      const res = await request<{ householdSize: number }>('/profile/household-size', 'PATCH', {
        householdSize: e.detail,
      })
      this.setData({ 'profile.householdSize': res.householdSize })
    } catch (err) {
      this.setData({ error: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  setFilter(e: WechatMiniprogram.TouchEvent) {
    const key = e.currentTarget.dataset.filter as FilterKey
    this.setData({ filter: key }, () => {
      this.loadFoods().catch((err) => this.setData({ error: message(err) }))
    })
  },

  onSearchInput(e: WechatMiniprogram.Input) {
    this.setData({ keyword: e.detail.value })
  },

  doSearch() {
    this.loadFoods().catch((err) => this.setData({ error: message(err) }))
  },

  clearSearch() {
    this.setData({ keyword: '' }, () => {
      this.loadFoods().catch((err) => this.setData({ error: message(err) }))
    })
  },

  goAdd(e: WechatMiniprogram.TouchEvent) {
    const mode = (e.currentTarget.dataset.mode as string) || 'manual'
    wx.navigateTo({ url: `/pages/mp03?mode=${mode}` })
  },

  tipReceipt() {
    wx.showToast({ title: '拍小票属第二迭代，请先用手动或同步账单', icon: 'none' })
  },

  goMatch() {
    this.setData({ selected: null })
    wx.switchTab({ url: '/pages/mp05' })
  },

  openNotices() {
    this.setData({ showNotices: true })
  },

  closeNotices() {
    this.setData({ showNotices: false })
  },

  async markNoticeRead(e: WechatMiniprogram.TouchEvent) {
    const id = Number(e.currentTarget.dataset.id)
    try {
      const res = await request<{ unreadCount: number }>(`/notify/notifications/${id}/read`, 'PUT')
      const notices = this.data.notices.map((n) => (n.id === id ? { ...n, read: true } : n))
      this.setData({ notices, unreadCount: res.unreadCount })
      const summary = await request<ExpirySummary>('/expiry/summary')
      this.setData({ summary })
    } catch (err) {
      wx.showToast({ title: message(err), icon: 'none' })
    }
  },

  openItem(e: WechatMiniprogram.TouchEvent) {
    const id = Number(e.currentTarget.dataset.id)
    const item = [...this.data.overdueList, ...this.data.activeList].find((f) => f.foodId === id)
    if (!item) return
    const { units, defaultUnit } = consumeUnitsOf(item.unit)
    this.setData({
      selected: item,
      editing: false,
      editName: item.name,
      editZone: item.storageZone,
      editExpireDate: item.expireDate,
      editPrice: formatNum(item.price),
      consumeUnits: units,
      consumeUnit: defaultUnit,
      consumeQty: '',
      presets: quickPresets(item, defaultUnit),
      sheetError: '',
    })
  },

  closeSheet() {
    this.setData({ selected: null, editing: false, sheetError: '' })
  },

  noop() {
    /* 阻止遮罩穿透 */
  },

  pickConsumeUnit(e: WechatMiniprogram.TouchEvent) {
    const unit = e.currentTarget.dataset.unit as string
    const item = this.data.selected
    if (!item) return
    this.setData({ consumeUnit: unit, presets: quickPresets(item, unit), sheetError: '' })
  },

  pickPreset(e: WechatMiniprogram.TouchEvent) {
    this.setData({ consumeQty: String(e.currentTarget.dataset.val), sheetError: '' })
  },

  onConsumeQty(e: WechatMiniprogram.Input) {
    this.setData({ consumeQty: e.detail.value, sheetError: '' })
  },

  async submitConsume(useAll = false) {
    const { selected, consumeQty, consumeUnit, busy } = this.data
    if (!selected || busy) return
    const body: Record<string, unknown> = { operationId: `consume-${selected.foodId}-${Date.now()}` }
    if (useAll) {
      body.useAll = true
    } else {
      const num = Number(consumeQty.trim())
      if (!Number.isFinite(num) || num <= 0) return this.setData({ sheetError: '请输入大于 0 的消耗数量' })
      body.quantity = consumeQty.trim()
      body.unit = consumeUnit
    }
    this.setData({ busy: true, sheetError: '' })
    try {
      const flow = await request<FlowView>(`/inventory/foods/${selected.foodId}/consume`, 'POST', body)
      this.setData({
        selected: null,
        undo: flow.logId ? { logId: flow.logId, label: `已消耗「${selected.name}」` } : null,
      })
      await this.loadAll()
    } catch (err) {
      this.setData({ sheetError: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  consumePart() {
    this.submitConsume(false)
  },

  consumeAll() {
    this.submitConsume(true)
  },

  async discardAll() {
    const { selected, busy } = this.data
    if (!selected || busy) return
    const { confirm } = await wx.showModal({
      title: `丢弃「${selected.name}」？`,
      content: '将把当前剩余数量全部记为过期损耗，可在底部撤销。',
      confirmText: '确认丢弃',
    })
    if (!confirm) return
    this.setData({ busy: true, sheetError: '' })
    try {
      const flow = await request<FlowView>(`/inventory/foods/${selected.foodId}/discard`, 'POST', {
        operationId: `discard-${selected.foodId}-${Date.now()}`,
      })
      this.setData({
        selected: null,
        undo: flow.logId ? { logId: flow.logId, label: `已丢弃「${selected.name}」` } : null,
      })
      await this.loadAll()
    } catch (err) {
      this.setData({ sheetError: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  async updateLevel(e: WechatMiniprogram.TouchEvent) {
    const { selected, busy } = this.data
    if (!selected || busy) return
    const level = e.currentTarget.dataset.level as string
    this.setData({ busy: true, sheetError: '' })
    try {
      const flow = await request<FlowView>(`/inventory/foods/${selected.foodId}/remaining-level`, 'PUT', {
        operationId: `level-${selected.foodId}-${Date.now()}`,
        level,
      })
      this.setData({
        selected: null,
        undo: flow.logId ? { logId: flow.logId, label: `已更新「${selected.name}」余量` } : null,
      })
      if (!flow.logId) wx.showToast({ title: '调料余量已更新', icon: 'none' })
      await this.loadAll()
    } catch (err) {
      this.setData({ sheetError: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  async addSeasoningToShopping() {
    const { selected, busy } = this.data
    if (!selected || busy) return
    this.setData({ busy: true, sheetError: '' })
    try {
      await request('/shopping/items', 'POST', {
        ingredientName: selected.name,
        quantity: '1',
        unit: selected.unit,
      })
      this.setData({ selected: null })
      wx.showToast({ title: `已加入采购清单：${selected.name}`, icon: 'none' })
    } catch (err) {
      this.setData({ sheetError: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  toggleEdit() {
    this.setData({ editing: !this.data.editing, sheetError: '' })
  },

  onEditName(e: WechatMiniprogram.Input) {
    this.setData({ editName: e.detail.value })
  },

  onEditZone(e: WechatMiniprogram.TouchEvent) {
    this.setData({ editZone: e.currentTarget.dataset.zone as StorageZone })
  },

  onEditExpire(e: Change<{ value: string }>) {
    this.setData({ editExpireDate: e.detail.value })
  },

  onEditPrice(e: WechatMiniprogram.Input) {
    this.setData({ editPrice: e.detail.value })
  },

  async saveEdit() {
    const { selected, editName, editZone, editExpireDate, editPrice, busy } = this.data
    if (!selected || busy) return
    const name = editName.trim()
    if (!name || name.length > 20) return this.setData({ sheetError: '食材名称须为 1 至 20 字' })
    if (editExpireDate <= selected.purchaseDate) return this.setData({ sheetError: '过期日期必须晚于购买日期' })
    if (editPrice.trim() && (Number.isNaN(Number(editPrice)) || Number(editPrice) < 0))
      return this.setData({ sheetError: '金额不能为负' })
    const body: Record<string, unknown> = { name, storageZone: editZone, expireDate: editExpireDate }
    if (editPrice.trim() !== '') body.price = editPrice.trim()
    this.setData({ busy: true, sheetError: '' })
    try {
      await request(`/inventory/foods/${selected.foodId}`, 'PUT', body)
      this.setData({ selected: null, editing: false })
      wx.showToast({ title: '已保存修改', icon: 'none' })
      await this.loadAll()
    } catch (err) {
      this.setData({ sheetError: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  async revokeUndo() {
    const { undo, busy } = this.data
    if (!undo || busy) return
    this.setData({ busy: true })
    try {
      await request(`/inventory/logs/${undo.logId}/revoke`, 'POST')
      this.setData({ undo: null })
      wx.showToast({ title: '已撤销核销', icon: 'none' })
      await this.loadAll()
    } catch (err) {
      wx.showToast({ title: message(err), icon: 'none' })
    } finally {
      this.setData({ busy: false })
    }
  },

  dismissUndo() {
    this.setData({ undo: null })
  },
})
