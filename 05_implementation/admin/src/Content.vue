<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, query, time, error } from './api'

type Ingredient = { name: string; quantity?: string; unit?: string; mainIngredient: boolean }
type Recipe = {
  recipeId?: number; title: string; tags: string[]; servings: number; cookTimeMinutes: number
  ingredients: Ingredient[]; steps: string[]; imageUrls: string[]; featured: boolean
  auditStatus: string; version?: number
}
type Tip = { tipId?: number; title: string; content: string; dictId?: number; published: boolean }
const props = defineProps<{ tips: boolean }>()
const endpoint = '/admin/recipe/' + (props.tips ? 'tips' : 'recipes')
const units = ['g', 'kg', '斤', 'ml', 'L', '个', '颗', '瓶', '盒', '袋', '包', '把']
const states: Record<string, string> = props.tips
  ? { true: '已发布', false: '草稿' }
  : { DRAFT: '草稿', PUBLISHED: '已上架', TAKEN_DOWN: '已下架' }
const keyword = ref(''), status = ref(''), page = ref(1), total = ref(0)
const list = ref<(Recipe | Tip)[]>([]), loading = ref(false), saving = ref(false)
const recipe = ref<Recipe>(), tip = ref<Tip>(), title = ref(''), open = ref(false)
const tags = ref(''), steps = ref(''), images = ref(''), warning = ref('')
const ingredient = (): Ingredient => ({ name: '', mainIngredient: true })

async function load(n = 1) {
  if (loading.value) return
  loading.value = true
  try {
    const filter = props.tips ? { published: status.value } : { source: 'OFFICIAL', auditStatus: status.value }
    const result = await api<{ list: (Recipe | Tip)[]; total: number }>(
      endpoint + query({ keyword: keyword.value, page: n, size: 8, ...filter }),
    )
    list.value = result.list
    total.value = result.total
    page.value = n
  } catch (e) { error(e) }
  finally { loading.value = false }
}
onMounted(() => load())

function edit(row?: Recipe | Tip) {
  warning.value = ''
  title.value = row?.title || ''
  if (props.tips) {
    tip.value = row && 'published' in row ? { ...row } : { title: '', content: '', published: false }
  } else {
    const r = row && 'ingredients' in row ? row : undefined
    recipe.value = r ? { ...r, ingredients: r.ingredients.map(i => ({ ...i })) } : {
      title: '', tags: [], servings: 2, cookTimeMinutes: 15, ingredients: [ingredient()],
      steps: [], imageUrls: [], featured: false, auditStatus: 'DRAFT',
    }
    tags.value = (r?.tags || []).join('、')
    steps.value = (r?.steps || []).join('\n')
    images.value = (r?.imageUrls || []).join('\n')
  }
  open.value = true
}
const split = (s: string, re = /\n/) => s.split(re).map(t => t.trim()).filter(Boolean)
async function save(publish: boolean) {
  if (saving.value) return
  warning.value = ''
  if (title.value.trim().length < 2) return (warning.value = '标题至少填写两个字')
  let id: number | undefined, body: object
  if (tip.value) {
    const t = tip.value
    if (!t.content.trim()) return (warning.value = '请填写保鲜常识正文')
    id = t.tipId
    body = { title: title.value.trim(), content: t.content.trim(), dictId: t.dictId || null, published: publish }
  } else if (recipe.value) {
    const r = recipe.value
    id = r.recipeId
    if (!r.servings || !r.cookTimeMinutes) return (warning.value = '请填写份数和烹饪时长')
    if (!r.ingredients.some(i => i.mainIngredient)) return (warning.value = '至少需要一种主料')
    for (const i of r.ingredients) {
      if (!i.name.trim()) return (warning.value = '请补全配料名称')
      if (!!i.quantity !== !!i.unit || (i.quantity && (!/^\d+(\.\d{1,2})?$/.test(i.quantity) || +i.quantity <= 0)))
        return (warning.value = '用量和单位需同时填写，适量时两项都留空。用量应为正数，最多两位小数')
    }
    const imageKeys = split(images.value)
    if (imageKeys.length > 3) return (warning.value = '配图不能超过三张')
    if (!split(steps.value).length) return (warning.value = '请填写做法')
    body = {
      title: title.value.trim(), servings: r.servings, cookTimeMinutes: r.cookTimeMinutes, version: r.version,
      ingredients: r.ingredients.map(i => ({ name: i.name.trim(), mainIngredient: i.mainIngredient,
        ...(i.quantity ? { quantity: i.quantity, unit: i.unit } : {}) })),
      steps: split(steps.value), tags: [...new Set(split(tags.value, /[、,，]/))], imageKeys,
      publish: id && !publish ? undefined : publish,
    }
  } else return
  saving.value = true
  try {
    await api(endpoint + (id ? '/' + id : ''), id ? 'PUT' : 'POST', body)
    open.value = false
    ElMessage.success('已保存')
    await load(id ? page.value : 1)
  } catch (e) { warning.value = (e as Error).message }
  finally { saving.value = false }
}
async function change(row: Recipe, feature = false) {
  const down = row.auditStatus === 'PUBLISHED'
  const body: { version?: number; auditStatus?: string; featured?: boolean; reason?: string } = { version: row.version }
  if (feature) body.featured = !row.featured
  else {
    body.auditStatus = down ? 'TAKEN_DOWN' : 'PUBLISHED'
    if (down) {
      const result = await ElMessageBox.prompt('下架后用户将无法查看此菜谱。', '下架 ' + row.title, {
        inputPlaceholder: '下架原因（至少 5 个字）', inputValidator: s => (s || '').trim().length >= 5 || '请至少填写 5 个字',
      }).catch(() => null)
      if (!result) return
      body.reason = result.value.trim()
    }
  }
  try {
    await api(endpoint + '/' + row.recipeId + '/status', 'PATCH', body)
    await load(page.value)
  } catch (e) { error(e) }
}
async function remove(row: Tip) {
  const ok = await ElMessageBox.confirm('确认删除「' + row.title + '」？', '删除保鲜常识', { type: 'warning' }).catch(() => false)
  if (!ok) return
  try {
    await api(endpoint + '/' + row.tipId, 'DELETE')
    await load(list.value.length === 1 ? Math.max(page.value - 1, 1) : page.value)
  } catch (e) { error(e) }
}
</script>

<template>
  <section class="panel">
    <div class="between">
      <h2>{{ tips ? '保鲜常识' : '官方菜谱' }} · {{ total }}</h2>
      <el-button type="primary" @click="edit()">＋ 新增{{ tips ? '常识' : '菜谱' }}</el-button>
    </div>
    <form class="filters" @submit.prevent="load()">
      <el-input v-model="keyword" clearable :placeholder="tips ? '搜索常识标题' : '搜索菜名'" />
      <el-select v-model="status" clearable placeholder="全部状态">
        <el-option v-for="(label, key) in states" :key="key" :value="key" :label="label" />
      </el-select>
      <el-button native-type="submit" :loading="loading">查询</el-button>
    </form>
    <el-table v-loading="loading" :data="list" empty-text="暂无符合条件的内容">
      <el-table-column :label="tips ? '常识标题与摘要' : '菜名与分类'" min-width="190">
        <template #default="{ row }">
          <b>{{ row.title }}</b>
          <div class="muted">{{ tips ? row.content.slice(0, 44) : row.tags?.join(' · ') }}</div>
        </template>
      </el-table-column>
      <el-table-column :label="tips ? '关联字典编号' : '份量 / 耗时'" width="136">
        <template #default="{ row }">{{ tips ? row.dictId || '通用' : row.servings + ' 人 / ' + row.cookTimeMinutes + ' 分钟' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="144">
        <template #default="{ row }">
          <el-tag :type="row.published || row.auditStatus === 'PUBLISHED' ? 'success' : 'info'">
            {{ states[tips ? String(row.published) : row.auditStatus] }}
          </el-tag>
          <el-tag v-if="row.featured" type="warning">精选</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="更新时间" width="168">
        <template #default="{ row }">{{ time(row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" :width="tips ? 128 : 214" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="edit(row)">编辑</el-button>
          <el-button v-if="tips" link type="danger" @click="remove(row)">删除</el-button>
          <template v-else>
            <el-button link @click="change(row)">{{ row.auditStatus === 'PUBLISHED' ? '下架' : '上架' }}</el-button>
            <el-button v-if="row.auditStatus === 'PUBLISHED'" link type="primary" @click="change(row, true)">{{ row.featured ? '取消精选' : '设为精选' }}</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination :total="total" :page-size="8" :current-page="page" layout="prev, pager, next" @current-change="load" />
    <el-dialog v-model="open" :title="(title || '新增') + (tips ? ' · 保鲜常识' : ' · 官方菜谱')" width="730px" top="5vh" :close-on-click-modal="false">
      <el-form label-width="94px" @submit.prevent>
        <el-form-item :label="tips ? '标题' : '菜名'"><el-input v-model="title" maxlength="30" show-word-limit /></el-form-item>
        <template v-if="recipe">
          <div class="grid">
            <el-form-item label="基准人数"><el-input-number v-model="recipe.servings" :min="1" :max="10" :precision="0" /></el-form-item>
            <el-form-item label="耗时（分）"><el-input-number v-model="recipe.cookTimeMinutes" :min="1" :precision="0" /></el-form-item>
          </div>
          <el-form-item label="分类标签"><el-input v-model="tags" placeholder="多个标签用顿号分隔" /></el-form-item>
          <el-form-item label="用料">
            <div v-for="(i, n) in recipe.ingredients" :key="n" class="ingredient">
              <el-input v-model="i.name" maxlength="64" placeholder="配料名" />
              <el-input v-model.trim="i.quantity" placeholder="适量留空" />
              <el-select v-model="i.unit" clearable placeholder="单位">
                <el-option v-for="unit in units" :key="unit" :value="unit" />
              </el-select>
              <el-checkbox v-model="i.mainIngredient">主料</el-checkbox>
              <el-button link type="danger" @click="recipe.ingredients.splice(n, 1)">移除</el-button>
            </div>
            <el-button link type="primary" @click="recipe.ingredients.push(ingredient())">＋ 添加配料</el-button>
          </el-form-item>
          <el-form-item label="做法步骤"><el-input v-model="steps" type="textarea" :rows="4" placeholder="每行一个步骤" /></el-form-item>
          <el-form-item label="配图对象键"><el-input v-model="images" type="textarea" :rows="2" placeholder="每行一个，最多 3 张，如 recipe/1/tomato_egg.jpg" /></el-form-item>
        </template>
        <template v-if="tip">
          <el-form-item label="关联字典"><el-input-number v-model="tip.dictId" :min="1" :precision="0" placeholder="通用请留空" /></el-form-item>
          <el-form-item label="正文"><el-input v-model="tip.content" type="textarea" :rows="8" maxlength="2000" show-word-limit /></el-form-item>
        </template>
      </el-form>
      <p class="invalid" role="alert">{{ warning }}</p>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button :disabled="saving" @click="save(false)">{{ recipe?.recipeId ? '保存并保留状态' : '存为草稿' }}</el-button>
        <el-button v-if="recipe?.auditStatus !== 'PUBLISHED'" type="primary" :loading="saving" @click="save(true)">保存并发布</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.ingredient { display: grid; width: 100%; grid-template-columns: 1fr 110px 100px 64px 44px; gap: 10px; margin-bottom: 8px; }
.ingredient .el-checkbox { margin: 0; }
</style>
