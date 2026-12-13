<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { admin, api, sys, error, time, query } from './api'

const roles = { USER: '普通用户', SYSTEM_ADMIN: '系统管理员', CONTENT_ADMIN: '内容管理员' }
const states = { NORMAL: '正常', LOCKED: '临时锁定', BANNED: '已封禁' }
type Account = {
  userId: number
  username: string | null
  role: keyof typeof roles
  accountStatus: keyof typeof states
  lockUntil: string
  createdAt: string
  wechatBound: boolean
}
type Accounts = { list: Account[]; total: number; lockedCount: number; bannedCount: number }
const filters = reactive({ keyword: '', role: '', accountStatus: '' })
const page = ref(1),
  result = ref<Accounts>(),
  total = ref<number>(),
  today = ref<number>()
const target = ref<Account>(),
  reason = ref(''),
  show = ref(false),
  saving = ref(false),
  loading = ref(false)
async function load(n = 1) {
  if (loading.value) return
  loading.value = true
  try {
    const date = new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10)
    const all = Object.values(filters).every((v) => !v)
    const [list, audit, count] = await Promise.all([
      api<Accounts>(sys + 'accounts' + query({ ...filters, page: n, size: 10 })),
      api<{ total: number }>(sys + 'audit-logs' + query({ from: date + 'T00:00:00+08:00', size: 1 })),
      all ? null : api<Accounts>(sys + 'accounts?size=1'),
    ])
    page.value = n
    result.value = list
    today.value = audit.total
    total.value = count?.total ?? list.total
  } catch (e) {
    error(e)
  } finally {
    loading.value = false
  }
}
function open(row: Account) {
  target.value = row
  reason.value = ''
  show.value = true
}
async function submit() {
  const row = target.value
  if (!row || row.userId === admin.value?.userId || reason.value.trim().length < 5 || saving.value) return
  saving.value = true
  try {
    await api(sys + 'accounts/' + row.userId + '/status', 'PUT', {
      action: row.accountStatus === 'BANNED' ? 'UNBAN' : 'BAN',
      reason: reason.value.trim(),
    })
    show.value = false
    ElMessage.success('账号状态已更新')
    await load(result.value?.list.length === 1 ? 1 : page.value)
  } catch (e) {
    error(e)
  } finally {
    saving.value = false
  }
}
function reset() {
  filters.keyword = filters.role = filters.accountStatus = ''
  load()
}
onMounted(load)
</script>
<template>
  <div class="stats">
    <section
      class="panel"
      v-for="(value, name) in {
        注册账号总数: total,
        当前临时锁定: result?.lockedCount,
        已封禁账号: result?.bannedCount,
        今日审计事件: today,
      }"
      :key="name"
    >
      <span class="muted">{{ name }}</span
      ><b>{{ value ?? '—' }}</b>
    </section>
  </div>
  <section class="panel" v-loading="loading">
    <h2>用户账号与风控状态</h2>
    <form class="filters" @submit.prevent="load()">
      <el-input v-model.trim="filters.keyword" clearable placeholder="搜索用户名" />
      <el-select v-model="filters.role" clearable placeholder="全部角色"
        ><el-option v-for="(label, key) in roles" :key="key" :value="key" :label="label"
      /></el-select>
      <el-select v-model="filters.accountStatus" clearable placeholder="全部状态"
        ><el-option v-for="(label, key) in states" :key="key" :value="key" :label="label"
      /></el-select>
      <el-button type="primary" native-type="submit">查询</el-button>
      <el-button
        @click="reset"
        >重置</el-button
      >
    </form>
    <el-table :data="result?.list">
      <el-table-column label="编号" prop="userId" width="80" />
      <el-table-column label="用户名" min-width="150"
        ><template #default="{ row }"
          >{{ row.username || '未设用户名' }}{{ row.userId === admin?.userId ? '（本人）' : '' }}</template
        ></el-table-column
      >
      <el-table-column label="角色" width="115"
        ><template #default="{ row }">{{ roles[row.role as keyof typeof roles] }}</template></el-table-column
      >
      <el-table-column label="状态" width="105"
        ><template #default="{ row }"
          ><el-tag
            round
            :type="row.accountStatus === 'NORMAL' ? 'success' : row.accountStatus === 'LOCKED' ? 'warning' : 'danger'"
            >{{ states[row.accountStatus as keyof typeof states] }}</el-tag
          ></template
        ></el-table-column
      >
      <el-table-column label="微信" width="84"
        ><template #default="{ row }">{{ row.wechatBound ? '已绑定' : '未绑定' }}</template></el-table-column
      >
      <el-table-column label="锁定至" min-width="165"
        ><template #default="{ row }">{{ time(row.lockUntil) }}</template></el-table-column
      >
      <el-table-column label="注册时间" min-width="165"
        ><template #default="{ row }">{{ time(row.createdAt) }}</template></el-table-column
      >
      <el-table-column label="操作" width="90" fixed="right"
        ><template #default="{ row }">
          <el-button
            plain
            size="small"
            :type="row.accountStatus === 'BANNED' ? 'success' : 'danger'"
            :disabled="row.userId === admin?.userId"
            @click="open(row)"
            >{{ row.accountStatus === 'BANNED' ? '解封' : '封禁' }}</el-button
          >
        </template></el-table-column
      >
    </el-table>
    <el-pagination
      layout="total, prev, pager, next"
      :total="result?.total || 0"
      :current-page="page"
      @current-change="load"
    />
  </section>
  <el-dialog
    v-model="show"
    width="450"
    :title="target?.accountStatus === 'BANNED' ? '解封账号' : '封禁账号'"
    :close-on-click-modal="false"
  >
    <p>{{ target?.username || '微信用户' }}　#{{ target?.userId }}</p>
    <el-alert
      style="margin: 16px 0"
      :closable="false"
      type="warning"
      :title="
        target?.accountStatus === 'BANNED'
          ? '解封后可重新登录，失败计数将清零。'
          : '封禁后，该账号将立即在所有设备上退出。'
      "
    />
    <el-input
      v-model="reason"
      type="textarea"
      :rows="4"
      maxlength="200"
      show-word-limit
      placeholder="填写处理原因（至少 5 字）"
    />
    <p class="invalid" v-if="reason && reason.trim().length < 5">请填写至少 5 字的原因</p>
    <template #footer
      ><el-button @click="show = false">取消</el-button
      ><el-button
        :type="target?.accountStatus === 'BANNED' ? 'primary' : 'danger'"
        :disabled="reason.trim().length < 5"
        :loading="saving"
        @click="submit"
        >{{ target?.accountStatus === 'BANNED' ? '确认解封' : '确认封禁并吊销会话' }}</el-button
      ></template
    >
  </el-dialog>
</template>
<style scoped>
.stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}
.stats b {
  display: block;
  font-size: 27px;
  margin-top: 6px;
}
.stats section:nth-child(2) b {
  color: #ae5500;
}
.stats section:nth-child(3) b {
  color: #cf2631;
}
</style>
