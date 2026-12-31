import { request, Change, requireUser, message } from '../api'

type Mode = 'manual' | 'barcode' | 'bill'
type StorageZone = 'FRIDGE' | 'FREEZER' | 'AMBIENT'
type BillChannel = 'PAY_BILL' | 'GROCERY_ORDER'

type FoodEstimate = {
  dictId: number | null
  category: string | null
  storageZone: StorageZone | null
  suggestedExpireDate: string | null
  estimatedDays: number | null
  overstock: boolean
  hint: string
}

type BillSummary = {
  billRef: string
  merchant: string
  paidAt: string
  totalAmount: string
  itemCount: number
  imported: boolean
}

type BatchView = {
  batchId: number
  source: string
  purchaseDate: string | null
  totalAmount?: string
  totalWarning?: boolean
  filteredCount?: number
  items: { preId: number; rawName: string; itemType: string; quantity: string; unit: string }[]
}

const CATEGORIES = [
  { key: 'VEGETABLE', label: '蔬菜' },
  { key: 'FRUIT', label: '水果' },
  { key: 'MEAT', label: '肉禽' },
  { key: 'SEAFOOD', label: '水产海鲜' },
  { key: 'EGG_DAIRY', label: '蛋奶' },
  { key: 'SOY', label: '豆制品' },
  { key: 'STAPLE', label: '主食谷物' },
  { key: 'SEASONING', label: '调味干货' },
  { key: 'SNACK_DRINK', label: '零食饮品' },
  { key: 'OTHER_FOOD', label: '其他食材' },
]

const UNITS = ['g', 'kg', '斤', 'ml', 'L', '个', '颗', '把', '盒', '瓶', '袋', '包']
const ZONES: { key: StorageZone; label: string }[] = [
  { key: 'FRIDGE', label: '冷藏' },
  { key: 'FREEZER', label: '冷冻' },
  { key: 'AMBIENT', label: '常温' },
]
const SAMPLE_BARCODES = ['6901234567890', '6901234567891', '6901234567892']

function formatDate(d: Date) {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

Page({
  manualExpiry: false,
  estimateRequest: 0,

  data: {
    mode: 'manual' as Mode,
    categories: CATEGORIES,
    categoryLabels: CATEGORIES.map((c) => c.label),
    units: UNITS,
    zones: ZONES,
    sampleBarcodes: SAMPLE_BARCODES,
    today: formatDate(new Date()),

    // 手动入库字段
    name: '',
    categoryIndex: 0,
    quantity: '500',
    unitIndex: 0,
    price: '',
    storageZone: 'FRIDGE' as StorageZone,
    purchaseDate: formatDate(new Date()),
    expireDate: '',
    needManualExpire: false,
    estimate: null as FoodEstimate | null,

    // 扫码与账单预录入字段
    barcode: '',
    barcodeFallback: false,
    billChannel: 'PAY_BILL' as BillChannel,
    bills: [] as BillSummary[],
    loadingBills: false,
    createdBatch: null as BatchView | null,
    handoffNote: '',

    busy: false,
    error: '',
  },

  onLoad(query: Record<string, string | undefined>) {
    if (!requireUser()) return
    const m = query.mode
    if (m === 'barcode' || m === 'bill') {
      this.setData({ mode: m })
      if (m === 'bill') this.loadBills()
    }
  },

  switchMode(e: WechatMiniprogram.TouchEvent) {
    const mode = e.currentTarget.dataset.mode as Mode
    this.setData({ mode, error: '', barcodeFallback: false, handoffNote: '' })
    if (mode === 'bill' && this.data.bills.length === 0) this.loadBills()
  },

  // ---------- 手动入库与耗速预估 ----------

  onName(e: WechatMiniprogram.Input) {
    this.manualExpiry = false
    this.estimateRequest++
    this.setData({ name: e.detail.value, expireDate: '', needManualExpire: false, estimate: null, error: '' })
  },

  onCategory(e: Change<{ value: string }>) {
    this.setData({ categoryIndex: Number(e.detail.value) })
  },

  onQuantity(e: WechatMiniprogram.Input) {
    this.estimateRequest++
    this.setData({ quantity: e.detail.value, estimate: null, error: '' })
  },

  onUnit(e: Change<{ value: string }>) {
    this.setData({ unitIndex: Number(e.detail.value), estimate: null })
    this.refreshEstimate(false)
  },

  onPrice(e: WechatMiniprogram.Input) {
    this.setData({ price: e.detail.value, error: '' })
  },

  onZone(e: WechatMiniprogram.TouchEvent) {
    const storageZone = e.currentTarget.dataset.zone as StorageZone
    this.manualExpiry = false
    this.setData({ storageZone, expireDate: '', needManualExpire: false, estimate: null, error: '' })
    this.refreshEstimate(true)
  },

  onPurchaseDate(e: Change<{ value: string }>) {
    this.manualExpiry = false
    this.setData({ purchaseDate: e.detail.value, expireDate: '', needManualExpire: false, estimate: null, error: '' })
    this.refreshEstimate(true)
  },

  onExpireDate(e: Change<{ value: string }>) {
    this.manualExpiry = true
    this.setData({ expireDate: e.detail.value, needManualExpire: false, estimate: null, error: '' })
    this.refreshEstimate(false)
  },

  triggerEstimate() {
    this.refreshEstimate(true)
  },

  async refreshEstimate(applyCategory: boolean) {
    const requestId = ++this.estimateRequest
    const name = this.data.name.trim()
    if (!name) return
    const params: Record<string, string> = {
      name,
      storageZone: this.data.storageZone,
      purchaseDate: this.data.purchaseDate,
    }
    const qty = Number(this.data.quantity.trim())
    if (Number.isFinite(qty) && qty > 0) {
      params.quantity = this.data.quantity.trim()
      params.unit = UNITS[this.data.unitIndex]
    }
    if (this.manualExpiry) params.expireDate = this.data.expireDate
    try {
      const est = await request<FoodEstimate>('/inventory/foods/estimate', 'GET', params)
      if (requestId !== this.estimateRequest) return
      const patch: Record<string, unknown> = { estimate: est }
      if (applyCategory && est.category) {
        const idx = CATEGORIES.findIndex((c) => c.key === est.category)
        if (idx >= 0) patch.categoryIndex = idx
      }
      if (!this.manualExpiry) {
        patch.expireDate = est.suggestedExpireDate || ''
        patch.needManualExpire = !est.suggestedExpireDate
      }
      this.setData(patch)
    } catch {
      /* 预估失败不阻塞手动填单 */
    }
  },

  async submitManual() {
    const { name, categoryIndex, quantity, unitIndex, price, storageZone, purchaseDate, expireDate, today, busy } =
      this.data
    if (busy) return
    const trimmed = name.trim()
    if (!trimmed || trimmed.length > 20) return this.setData({ error: '食材名称须为 1 至 20 字' })
    const qtyNum = Number(quantity.trim())
    if (!Number.isFinite(qtyNum) || qtyNum <= 0) return this.setData({ error: '数量必须大于 0' })
    if (price.trim() !== '') {
      const p = Number(price.trim())
      if (!Number.isFinite(p) || p < 0) return this.setData({ error: '购买金额不能为负数' })
    }
    if (purchaseDate > today) return this.setData({ error: '购买日期不能晚于今天' })
    if (!expireDate) return this.setData({ error: '请填写过期日期' })
    if (expireDate <= purchaseDate) return this.setData({ error: '过期日期必须晚于购买日期' })

    const body: Record<string, unknown> = {
      name: trimmed,
      category: CATEGORIES[categoryIndex].key,
      quantity: quantity.trim(),
      unit: UNITS[unitIndex],
      storageZone,
      purchaseDate,
      expireDate,
    }
    if (price.trim() !== '') body.price = price.trim()

    this.setData({ busy: true, error: '' })
    try {
      await request('/inventory/foods', 'POST', body)
      wx.showToast({ title: '已入库并记入食品账', icon: 'none' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/mp02' })
      }, 300)
    } catch (e) {
      this.setData({ error: message(e) })
    } finally {
      this.setData({ busy: false })
    }
  },

  // ---------- 扫码建批（强制预录入隔离 U5） ----------

  onBarcode(e: WechatMiniprogram.Input) {
    this.setData({ barcode: e.detail.value, error: '', barcodeFallback: false })
  },

  pickSampleBarcode(e: WechatMiniprogram.TouchEvent) {
    this.setData({ barcode: String(e.currentTarget.dataset.code), error: '', barcodeFallback: false })
  },

  async scanBarcode() {
    try {
      const res = await wx.scanCode({ scanType: ['barCode'] })
      if (res.result) {
        this.setData({ barcode: res.result.trim(), error: '', barcodeFallback: false })
        await this.importBarcode()
      }
    } catch {
      this.setData({ error: '未获取到条码，可手动输入 13 位 EAN 条码' })
    }
  },

  async importBarcode() {
    const code = this.data.barcode.trim()
    if (this.data.busy) return
    if (!/^\d{13}$/.test(code)) return this.setData({ error: '请输入 13 位数字条码（EAN-13）' })
    this.setData({ busy: true, error: '', barcodeFallback: false, createdBatch: null, handoffNote: '' })
    try {
      const batch = await request<BatchView>('/preentry/batches', 'POST', { source: 'BARCODE', barcode: code })
      this.openPreentryBatch(batch)
    } catch (e) {
      this.setData({ error: message(e), barcodeFallback: true })
    } finally {
      this.setData({ busy: false })
    }
  },

  fallbackToManual() {
    this.setData({ mode: 'manual', error: '', barcodeFallback: false })
  },

  // ---------- 同步账单建批（API-PRE-08 / API-PRE-01） ----------

  switchBillChannel(e: WechatMiniprogram.TouchEvent) {
    const billChannel = e.currentTarget.dataset.channel as BillChannel
    this.setData({ billChannel, error: '' }, () => this.loadBills())
  },

  async loadBills() {
    this.setData({ loadingBills: true, error: '' })
    try {
      const bills = await request<BillSummary[]>('/preentry/bills', 'GET', {
        source: this.data.billChannel,
        days: 7,
      })
      this.setData({ bills })
    } catch (e) {
      this.setData({ error: message(e), bills: [] })
    } finally {
      this.setData({ loadingBills: false })
    }
  },

  async importBill(e: WechatMiniprogram.TouchEvent) {
    if (this.data.busy) return
    const billRef = String(e.currentTarget.dataset.ref)
    this.setData({ busy: true, error: '', createdBatch: null, handoffNote: '' })
    try {
      const batch = await request<BatchView>('/preentry/batches', 'POST', {
        source: this.data.billChannel,
        billRef,
      })
      this.openPreentryBatch(batch)
    } catch (err) {
      this.setData({ error: message(err) })
    } finally {
      this.setData({ busy: false })
    }
  },

  openPreentryBatch(batch: BatchView) {
    this.setData({ createdBatch: batch })
    wx.navigateTo({
      url: `/pages/mp04?batchId=${batch.batchId}`,
      fail: () => {
        this.setData({
          handoffNote: `预录入批次 #${batch.batchId} 已创建（共 ${batch.items.length} 项待复核）。mp04 预录入复核页尚未注册，接入后将自动跳转复核确认。`,
        })
      },
    })
  },
})
