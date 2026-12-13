<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { api, sys, query, time, error } from './api'
type Audit = {
  id: number
  traceId: string
  operatorId: number | null
  occurredAt: string
  action: string
  target: string
  beforeValue: unknown
  afterValue: unknown
  result: string
}
const filters = reactive({ traceId: '', operatorId: '', action: '' })
const range = ref<string[]>([]),
  rows = ref<Audit[]>([]),
  page = ref(1),
  total = ref(0),
  loading = ref(false)
async function load(n = 1) {
  if (loading.value) return
  const [start, end] = range.value || []
  if (start && Date.parse(end) - Date.parse(start) >= 90 * 86400000) return error(new Error('请选择不超过 90 天的范围'))
  if (filters.operatorId && !/^\d+$/.test(filters.operatorId)) return error(new Error('操作人编号须为数字'))
  loading.value = true
  try {
    const params = query({
      ...filters,
      from: start && start + 'T00:00:00+08:00',
      to: end && end + 'T23:59:59.999+08:00',
      page: n,
      size: 5,
    })
    const result = await api<{ list: Audit[]; total: number }>(sys + 'audit-logs' + params)
    page.value = n
    total.value = result.total
    rows.value = result.list
  } catch (e) {
    error(e)
  } finally {
    loading.value = false
  }
}
function reset() {
  filters.traceId = filters.operatorId = filters.action = ''
  range.value = []
  load()
}
onMounted(load)
</script>
<template>
  <section class="panel" v-loading="loading">
    <div class="between">
      <h2>安全审计日志</h2>
      <el-tag round>只读检索</el-tag>
    </div>
    <form class="filters" @submit.prevent="load()">
      <el-input v-model.trim="filters.traceId" clearable placeholder="请求编号 traceId" />
      <el-input v-model.trim="filters.operatorId" clearable placeholder="操作人编号" style="width: 140px" />
      <el-input v-model.trim="filters.action" clearable placeholder="动作编码" style="width: 155px" />
      <el-date-picker
        v-model="range"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        style="max-width: 280px"
      />
      <el-button type="primary" native-type="submit">检索</el-button>
      <el-button
        @click="reset"
        >重置</el-button
      >
    </form>
    <el-table :data="rows">
      <el-table-column type="expand"
        ><template #default="{ row }">
          <div class="detail">
            请求编号　{{ row.traceId }}
            <pre>变更前　{{JSON.stringify(row.beforeValue,null,2)}}<br/>变更后　{{JSON.stringify(row.afterValue,null,2)}}</pre>
          </div>
        </template></el-table-column
      >
      <el-table-column label="时间（北京时间）" width="180"
        ><template #default="{ row }">{{ time(row.occurredAt) }}</template></el-table-column
      >
      <el-table-column label="请求编号" prop="traceId" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作人" width="90"
        ><template #default="{ row }">{{ row.operatorId ?? '匿名' }}</template></el-table-column
      >
      <el-table-column label="动作编码" prop="action" min-width="162" />
      <el-table-column label="目标对象" prop="target" min-width="130" />
      <el-table-column label="结果" width="84"
        ><template #default="{ row }"
          ><el-tag round :type="row.result === 'SUCCESS' ? 'success' : 'danger'">{{
            row.result === 'SUCCESS' ? '成功' : '失败'
          }}</el-tag></template
        ></el-table-column
      >
    </el-table>
    <el-pagination
      layout="total, prev, pager, next"
      :current-page="page"
      :page-size="5"
      :total="total"
      @current-change="load"
    />
  </section>
</template>
<style scoped>
.detail {
  padding: 0 24px;
  overflow-wrap: anywhere;
}
pre {
  white-space: pre-wrap;
}
</style>
