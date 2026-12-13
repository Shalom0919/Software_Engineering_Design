<script setup lang="ts">
import { onMounted, reactive, ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, sys, query, error } from './api'

const emit = defineEmits(['changed'])
const categories: Record<string, string> = {
  VEGETABLE: '蔬菜',
  FRUIT: '水果',
  MEAT: '肉类',
  SEAFOOD: '水产',
  EGG_DAIRY: '蛋奶',
  SOY: '豆制品',
  STAPLE: '主食',
  SEASONING: '调料',
  SNACK_DRINK: '零食饮料',
  OTHER_FOOD: '其他食材',
  HOUSEHOLD: '日用百货',
}
const zones: Record<string, string> = { FRIDGE: '冷藏', FREEZER: '冷冻', AMBIENT: '常温' }
const units = ['g', 'kg', '斤', 'ml', 'L', '个', '颗', '把', '盒', '瓶', '袋', '包']
const days = { fridgeDefaultDays: '冷藏', freezerDefaultDays: '冷冻', ambientDefaultDays: '常温' }
type Entry = {
  dictId?: number
  stdName: string
  itemType: string
  category: string
  defaultZone: string | null
  baseUnit: string | null
  dailyRatePerPerson: string | null
} & Record<keyof typeof days, number | null>
const endpoint = sys + 'dict-items'
const filters = reactive({ keyword: '', itemType: '', category: '' })
const list = ref<Entry[]>([]),
  total = ref(0),
  page = ref(1),
  loading = ref(false)
const draft = ref<Entry>(),
  saving = ref(false),
  show = ref(false)
async function load(n = 1) {
  if (loading.value) return
  loading.value = true
  try {
    const result = await api<{ list: Entry[]; total: number }>(endpoint + query({ ...filters, page: n, size: 5 }))
    list.value = result.list
    total.value = result.total
    page.value = n
  } catch (e) {
    error(e)
  } finally {
    loading.value = false
  }
}
function edit(row?: Entry) {
  draft.value = row
    ? { ...row }
    : {
        stdName: '',
        itemType: 'FOOD',
        category: '',
        defaultZone: null,
        baseUnit: null,
        dailyRatePerPerson: null,
        fridgeDefaultDays: null,
        freezerDefaultDays: null,
        ambientDefaultDays: null,
      }
  show.value = true
}
const invalid = computed(() => {
  const d = draft.value
  if (!d?.stdName.trim() || d.stdName.trim().length > 20) return '标准名称须为 1 至 20 字'
  if (d.itemType === 'NON_FOOD') return ''
  if (!d.category || d.category === 'HOUSEHOLD' || !d.defaultZone || !d.baseUnit)
    return '请选择品类、默认分区与基本单位'
  if (d.dailyRatePerPerson && !/^\d{1,8}(\.\d{1,4})?$/.test(d.dailyRatePerPerson))
    return '耗速须为非负数，整数最多 8 位，小数最多 4 位'
  return ''
})
async function save() {
  if (!draft.value || invalid.value || saving.value) return
  const { dictId, ...d } = draft.value
  const body =
    d.itemType === 'FOOD'
      ? { ...d, dailyRatePerPerson: d.dailyRatePerPerson || null }
      : { stdName: d.stdName, itemType: d.itemType, category: 'HOUSEHOLD' }
  saving.value = true
  try {
    await api(endpoint + (dictId ? '/' + dictId : ''), dictId ? 'PUT' : 'POST', body)
    show.value = false
    ElMessage.success('字典已保存')
    emit('changed')
    await load(dictId ? page.value : 1)
  } catch (e) {
    error(e)
  } finally {
    saving.value = false
  }
}
async function remove(row: Entry) {
  if (
    !(await ElMessageBox.confirm('确认删除“' + row.stdName + '”？已入库记录将保留。', '删除词条', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning',
    }).catch(() => false))
  )
    return
  try {
    await api(endpoint + '/' + row.dictId, 'DELETE')
    ElMessage.success('词条已删除')
    emit('changed')
    await load(list.value.length === 1 ? Math.max(1, page.value - 1) : page.value)
  } catch (e) {
    error(e)
  }
}
function reset() {
  filters.keyword = filters.category = filters.itemType = ''
  load()
}
onMounted(load)
</script>
<template>
  <section class="panel" v-loading="loading">
    <div class="between">
      <h2>标准食材与日用品字典</h2>
      <el-button type="primary" @click="edit()">＋ 新增词条</el-button>
    </div>
    <form class="filters" @submit.prevent="load()">
      <el-input v-model.trim="filters.keyword" placeholder="搜索标准名称" clearable />
      <el-select v-model="filters.itemType" clearable placeholder="全部类型"
        ><el-option label="食材" value="FOOD" /><el-option label="日用品" value="NON_FOOD"
      /></el-select>
      <el-select v-model="filters.category" clearable placeholder="全部品类"
        ><el-option v-for="(name, key) in categories" :key="key" :value="key" :label="name"
      /></el-select>
      <el-button native-type="submit" type="primary">查询</el-button>
      <el-button
        @click="reset"
        >重置</el-button
      >
    </form>
    <el-table :data="list">
      <el-table-column label="编号" prop="dictId" width="68" />
      <el-table-column label="标准名称" prop="stdName" min-width="120" />
      <el-table-column label="类型" width="90"
        ><template #default="{ row }">{{ row.itemType === 'FOOD' ? '食材' : '日用品' }}</template></el-table-column
      >
      <el-table-column label="品类" min-width="100"
        ><template #default="{ row }">{{ categories[row.category] }}</template></el-table-column
      >
      <el-table-column label="分区"
        ><template #default="{ row }">{{ zones[row.defaultZone] || '—' }}</template></el-table-column
      >
      <el-table-column label="冷藏 / 冷冻 / 常温（天）" min-width="185"
        ><template #default="{ row }"
          >{{ row.fridgeDefaultDays ?? '—' }} / {{ row.freezerDefaultDays ?? '—' }} /
          {{ row.ambientDefaultDays ?? '—' }}</template
        ></el-table-column
      >
      <el-table-column label="单位"
        ><template #default="{ row }">{{ row.baseUnit || '—' }}</template></el-table-column
      >
      <el-table-column label="人均日耗速" min-width="120"
        ><template #default="{ row }">{{ row.dailyRatePerPerson ?? '—' }}</template></el-table-column
      >
      <el-table-column label="操作" fixed="right" width="120"
        ><template #default="{ row }"
          ><el-button link type="primary" @click="edit(row)">编辑</el-button
          ><el-button link type="danger" @click="remove(row)">删除</el-button></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      layout="total,prev,pager,next"
      :current-page="page"
      :page-size="5"
      :total="total"
      @current-change="load"
    />
  </section>
  <el-dialog v-model="show" :title="draft?.dictId ? '编辑词条' : '新增词条'" width="570" :close-on-click-modal="false">
    <div v-if="draft" class="grid">
      <label>标准名称<el-input v-model.trim="draft.stdName" maxlength="20" placeholder="输入标准名称" /></label>
      <label
        >类型<el-select v-model="draft.itemType"
          ><el-option label="食材" value="FOOD" /><el-option label="日用品" value="NON_FOOD" /></el-select
      ></label>
      <template v-if="draft.itemType === 'FOOD'">
        <label
          >品类<el-select v-model="draft.category"
            ><el-option
              v-for="(name, key) in categories"
              :key="key"
              :value="key"
              :label="name"
              :disabled="key === 'HOUSEHOLD'" /></el-select
        ></label>
        <label
          >默认分区<el-select v-model="draft.defaultZone"
            ><el-option v-for="(name, key) in zones" :key="key" :value="key" :label="name" /></el-select
        ></label>
        <label
          >基本单位<el-select v-model="draft.baseUnit"><el-option v-for="u in units" :key="u" :value="u" /></el-select
        ></label>
        <label>人均日耗速<el-input v-model.trim="draft.dailyRatePerPerson" placeholder="选填，最多 4 位小数" /></label>
        <label v-for="(name, key) in days" :key="key"
          >{{ name }}保质期（天）<el-input-number
            v-model="draft[key]"
            :min="1"
            :max="365"
            :precision="0"
            placeholder="选填"
            style="width: 100%"
        /></label>
        <p class="muted">保质期可填 1 至 365 天。常温留空时，入库需手填过期日。</p>
      </template>
      <p v-else>品类为日用百货，无需填写保质期。</p>
    </div>
    <template #footer
      ><div class="between">
        <span class="invalid">{{ invalid }}</span>
        <div>
          <el-button @click="show = false">取消</el-button
          ><el-button type="primary" :loading="saving" :disabled="!!invalid" @click="save">保存</el-button>
        </div>
      </div></template
    >
  </el-dialog>
</template>
