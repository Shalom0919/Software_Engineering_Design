<script setup lang="ts">
import { ref } from 'vue'
import { admin, api, setAdmin, error, type Admin } from './api'
import Accounts from './Accounts.vue'
import Configs from './Configs.vue'
import Dictionary from './Dictionary.vue'
import Audit from './Audit.vue'

const username = ref(''),
  password = ref(''),
  warning = ref(''),
  busy = ref(false)
const system = ['账号风控管理', '全局参数热配', '食材与日用品字典', '安全审计日志']
const content = ['官方菜谱管理', '保鲜常识维护']
const page = ref(0)
const auditRefresh = ref(0)

async function login() {
  if (busy.value) return
  if (!/^[a-zA-Z0-9_]{4,16}$/.test(username.value))
    return (warning.value = '请输入 4 至 16 位字母、数字或下划线组成的用户名')
  if (!/^.{8,20}$/.test(password.value)) return (warning.value = '请输入 8 至 20 位密码')
  busy.value = true
  try {
    const user = await api<Admin>('/admin/auth/login', 'POST', { username: username.value, password: password.value })
    page.value = 0
    setAdmin(user)
    warning.value = password.value = ''
  } catch (e) {
    warning.value = (e as Error).message
  } finally {
    busy.value = false
  }
}
async function logout() {
  busy.value = true
  try {
    await api('/auth/logout', 'POST')
    setAdmin(null)
  } catch (e) {
    error(e)
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main v-if="!admin" class="login">
    <form class="panel" @submit.prevent="login">
      <div class="brand"><b>鲜</b>鲜厨管家</div>
      <h1>管理工作台登录</h1>
      <label
        >管理员账号<el-input
          v-model.trim="username"
          size="large"
          autocomplete="username"
          placeholder="输入用户名"
          @input="warning = ''"
      /></label>
      <label
        >密码<el-input
          v-model="password"
          type="password"
          size="large"
          autocomplete="current-password"
          show-password
          placeholder="输入密码"
          @input="warning = ''"
      /></label>
      <p class="invalid" role="alert">{{ warning }}</p>
      <el-button type="primary" size="large" native-type="submit" :loading="busy" style="width: 100%">登录</el-button>
      <p class="muted">普通用户请在鲜厨管家小程序登录</p>
    </form>
  </main>
  <div v-else class="workspace">
    <aside>
      <div class="brand"><b>鲜</b>鲜厨管家 · 管理后台</div>
      <div class="role">{{ admin.role === 'SYSTEM_ADMIN' ? '系统' : '内容' }}管理员工作台</div>
      <nav>
        <button
          v-for="(label, i) in admin.role === 'SYSTEM_ADMIN' ? system : content"
          :key="label"
          :aria-current="page === i ? 'page' : undefined"
          @click="page = i"
        >
          {{ label }}
        </button>
      </nav>
    </aside>
    <main>
      <header>
        <span
          >工作台　/　<strong>{{ (admin.role === 'SYSTEM_ADMIN' ? system : content)[page] }}</strong></span
        >
        <div class="bar">
          <el-tag round>北京时间 UTC+8</el-tag>{{ admin.username
          }}<el-button :loading="busy" @click="logout">退出登录</el-button>
        </div>
      </header>
      <div class="body">
        <template v-if="admin.role === 'SYSTEM_ADMIN'">
          <Accounts v-if="page === 0" />
          <Configs v-else-if="page === 1" />
          <template v-else>
            <Dictionary v-if="page === 2" @changed="auditRefresh++" />
            <Audit :key="auditRefresh" />
          </template>
        </template>
        <section v-else class="panel"><el-empty :description="content[page] + '页面待接入'" /></section>
      </div>
    </main>
  </div>
</template>
