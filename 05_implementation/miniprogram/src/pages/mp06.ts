import { request, message, Profile, requireUser, session, Change } from '../api'
import { picture, RecipeCard } from '../recipes'

type Ingredient = { name: string; quantity?: string; unit?: string; stockState?: string }
type Recipe = RecipeCard & { ingredients: Ingredient[]; steps: string[]; servings: number; imageUrls: string[]; authorNickname?: string }
type Line = { foodId: number; foodName: string; unit: string; expireDate: string; availableQuantity: string; deductQuantity?: string; unitMismatch: boolean }
type Plan = { operationId: string; lines: Line[]; skipped: string[] }
const path = (id: number) => '/recipe/recipes/' + id

Page({
  data: {
    id: 0, recipe: null as Recipe | null, servings: 2, images: [] as string[], tags: '',
    busy: false, error: '', plan: null as Plan | null, skipped: '', planError: '',
  },
  onLoad(options) {
    this.setData({ id: Number(options.id) })
    this.loadRecipe()
  },
  async loadRecipe(servings?: number) {
    if (this.data.busy) return
    this.setData({ busy: true, error: '' })
    try {
      if (!servings && session()?.token) servings = (await request<Profile>('/profile')).householdSize
      const recipe = await request<Recipe>(path(this.data.id), 'GET', servings ? { servings } : {})
      const images = recipe.imageUrls.length ? recipe.imageUrls.map(picture) : [picture()]
      this.setData({ recipe, images, tags: recipe.tags?.join(' · ') || '', servings: servings || recipe.servings })
    } catch (e) { this.setData({ error: message(e) }) }
    finally { this.setData({ busy: false }) }
  },
  retry() { this.loadRecipe(this.data.recipe ? this.data.servings : undefined) },
  resize(e: Change<number>) { this.loadRecipe(Number(e.detail)) },
  async add() {
    if (this.data.busy || !requireUser()) return
    this.setData({ busy: true })
    try {
      const choice = await wx.showActionSheet({ itemList: ['只买缺料（扣除已有库存）', '按菜谱全量购买'] })
      const result = await request<{ items: unknown[] }>('/shopping/items/from-recipes', 'POST', {
        recipes: [{ recipeId: this.data.id, servings: this.data.servings }], source: 'RECIPE', deductStock: choice.tapIndex === 0,
      })
      if (!result.items.length) return wx.showToast({ title: '无需补买食材', icon: 'none' })
      const answer = await wx.showModal({ title: '已更新 ' + result.items.length + ' 项采购清单', confirmText: '查看清单', cancelText: '继续看菜' })
      if (answer.confirm) wx.switchTab({ url: '/pages/mp08' })
    } catch (e) {
      if (!(e as {errMsg?: string}).errMsg?.includes('cancel')) wx.showToast({ title: message(e), icon: 'none' })
    } finally { this.setData({ busy: false }) }
  },
  async preview() {
    if (this.data.busy || !requireUser()) return
    this.setData({ busy: true, planError: '' })
    try {
      const plan = await request<Plan>(path(this.data.id) + '/deduction-preview', 'POST', { servings: this.data.servings })
      this.setData({ plan, skipped: plan.skipped.join('、') })
    } catch (e) { wx.showToast({ title: message(e), icon: 'none' }) }
    finally { this.setData({ busy: false }) }
  },
  close() { if (!this.data.busy) this.setData({ plan: null }) },
  edit(e: WechatMiniprogram.Input) {
    this.setData({ ['plan.lines[' + e.currentTarget.dataset.index + '].deductQuantity']: e.detail.value, planError: '' })
  },
  async confirm() {
    const { plan, id, busy } = this.data
    if (!plan || busy) return
    const lines = []
    for (const line of plan.lines) {
      const quantity = line.deductQuantity || ''
      if (line.unitMismatch) continue
      if (!/^\d+(\.\d{1,2})?$/.test(quantity) || Number(quantity) > Number(line.availableQuantity)) {
        return this.setData({ planError: line.foodName + '：请输入不超过库存的数量，最多两位小数' })
      }
      if (Number(quantity)) lines.push({ foodId: line.foodId, quantity, unit: line.unit })
    }
    if (!lines.length) return this.setData({ planError: '没有可扣减的食材' })
    this.setData({ busy: true })
    try {
      await request(path(id) + '/deduction', 'POST', { operationId: plan.operationId, lines })
      this.setData({ plan: null, busy: false })
      wx.showToast({ title: '已扣减库存' })
      await this.loadRecipe(this.data.servings)
    } catch (e) { this.setData({ planError: message(e) }) }
    finally { this.setData({ busy: false }) }
  },
})
