<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api, sys, time, error } from './api'
const rules = {
  maxLoginAttempts: ['连续密码错误上限', 3, 10, '次'],
  lockDurationMinutes: ['临时锁定时长', 5, 120, '分钟'],
  fridgeNearDays: ['冷藏与常温 · 接近临期', 1, 90, '天'],
  fridgeUrgentDays: ['冷藏与常温 · 临期', 0, 89, '天'],
  freezerNearDays: ['冷冻 · 接近临期', 1, 90, '天'],
  freezerUrgentDays: ['冷冻 · 临期', 0, 89, '天'],
  llmDailyLimit: ['大模型每日调用上限', 0, 100, '次 / 人'],
  auditRetentionDays: ['审计日志在线保留时长', 90, 3650, '天'],
  preEntryArchiveDays: ['已确认预录入记录保留时长', 30, 3650, '天'],
  receiptImageRetentionDays: ['小票原图保留时长', 7, 365, '天'],
} as const
type Key = keyof typeof rules
type Item = { configKey: Key; configValue: string; updatedAt: string }
const items = ref<Item[]>([]),
  values = ref({} as Record<Key, string>),
  busy = ref(false)
const changed = computed(() => items.value.filter((i) => values.value[i.configKey] !== i.configValue))
const latest = computed(() =>
  time(
    items.value
      .map((i) => i.updatedAt)
      .sort()
      .at(-1),
  ),
)
function invalid(k: Key) {
  const v = values.value[k],
    [, min, max] = rules[k]
  if (!/^\d+$/.test(v) || +v < min || +v > max) return '请填写范围内的整数'
  if (
    (k === 'fridgeUrgentDays' && +v >= +values.value.fridgeNearDays) ||
    (k === 'freezerUrgentDays' && +v >= +values.value.freezerNearDays)
  )
    return '临期天数必须小于接近临期天数'
  return ''
}
async function update(action: 'load' | 'reset' | 'save') {
  if (
    action === 'reset' &&
    !(await ElMessageBox.confirm('全部 10 项参数将恢复默认值，未保存的修改会丢失。', '恢复出厂默认', {
      confirmButtonText: '确认恢复',
      cancelButtonText: '取消',
    }).catch(() => false))
  )
    return
  busy.value = true
  try {
    const body =
      action === 'save'
        ? { items: changed.value.map(({ configKey }) => ({ configKey, configValue: values.value[configKey] })) }
        : undefined
    const result = await api<{ list: Item[] }>(
      sys + 'configs' + (action === 'reset' ? '/reset' : ''),
      action === 'save' ? 'PUT' : action === 'reset' ? 'POST' : 'GET',
      body,
    )
    items.value = result.list
    for (const i of result.list) values.value[i.configKey] = i.configValue
    if (action !== 'load') ElMessage.success('系统参数已生效')
  } catch (e) {
    error(e)
  } finally {
    busy.value = false
  }
}
onMounted(() => update('load'))
</script>
<template>
  <el-alert
    title="保存后立即生效，变更会写入审计日志。常温与冷藏共用临期阈值。"
    type="info"
    show-icon
    :closable="false"
  />
  <section class="panel" v-loading="busy">
    <h2>全局系统参数</h2>
    <el-button v-if="!items.length" @click="update('load')">重新加载</el-button>
    <template v-else>
      <div class="grid">
        <label v-for="([name, min, max, unit], key) in rules" :key="key">
          <div class="between">
            <b>{{ name }}</b
            ><small class="muted">{{ key }}</small>
          </div>
          <div class="bar">
            <el-input v-model="values[key]" :aria-label="name" inputmode="numeric" />{{ unit
            }}<span class="muted">范围 {{ min }} ～ {{ max }}</span>
          </div>
          <div class="invalid" v-if="invalid(key)">{{ invalid(key) }}</div>
        </label>
      </div>
      <footer class="between">
        <span class="muted">最近修改　{{ latest }}</span>
        <div>
          <el-button @click="update('reset')">恢复出厂默认</el-button>
          <el-button
            type="primary"
            :disabled="!changed.length || items.some((i) => invalid(i.configKey))"
            @click="update('save')"
            >校验并保存热更新</el-button
          >
        </div>
      </footer>
    </template>
  </section>
</template>
<style scoped>
.grid {
  margin: 16px 0 24px;
}
label {
  padding: 14px;
  background: #f8fafc;
  border: 1px solid #dce4ee;
  border-radius: 8px;
}
.bar {
  margin-top: 10px;
}
.el-input {
  width: 100px;
}
footer {
  padding-top: 16px;
  border-top: 1px solid #dae1ec;
}
</style>
