<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="side-logo">
        <div class="mark">芽</div>
        <div>
          <div class="nm">芽芽成长</div>
          <div class="sb">运营管理后台</div>
        </div>
      </div>

      <nav class="side-nav">
        <div v-for="group in navGroups" :key="group.label" class="side-group">
          <div class="g">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.name"
            :to="{ name: item.name }"
            class="side-item"
            :class="{ on: route.name === item.name }"
          >
            <el-icon><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
            <span v-if="item.badge && badges[item.badge]" class="count">{{ badges[item.badge] }}</span>
          </router-link>
        </div>
      </nav>

      <div class="side-bottom">
        <div class="side-who">
          <div class="avatar-dot">{{ initial }}</div>
          <div>
            <div class="nm">{{ adminName }}</div>
            <div class="rl">{{ roleLabel }}</div>
          </div>
        </div>
      </div>
    </aside>

    <div class="main-shell">
      <header class="topbar">
        <div class="crumb">
          <span>{{ route.meta.group || '工作台' }} /</span>
          <b> {{ route.meta.title }}</b>
        </div>
        <el-input
          v-model="keyword"
          class="top-search"
          size="small"
          placeholder="搜索订单号、食谱或提现单"
          style="width: 236px"
          clearable
          @keyup.enter="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="top-actions">
          <span class="tag-soft green">{{ todayLabel }}</span>
          <button class="icon-btn" title="刷新看板" @click="loadBadges">
            <el-icon><Refresh /></el-icon>
          </button>
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user-chip">
              <div class="avatar-dot">{{ initial }}</div>
              <div>
                <div style="font-size: 12px; font-weight: 600">{{ adminName }}</div>
                <div class="role">{{ roleLabel }}</div>
              </div>
              <el-icon style="color: var(--ink-4)"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>账号：{{ session.admin?.username }}</el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import { clearSession, hasPerm, roleLabel as roleLabelOf, session, setSession } from '../store'
import { fmtDateTime } from '../utils'

const route = useRoute()
const router = useRouter()
const keyword = ref('')
const badges = reactive({ recipes: 0, withdrawals: 0, orders: 0 })

const NAV_GROUPS = [
  {
    label: '概览',
    items: [{ name: 'dashboard', label: '数据概览', icon: 'DataBoard', perm: 'dashboard' }]
  },
  {
    label: '内容运营',
    items: [{ name: 'recipes', label: '食谱审核', icon: 'Dish', badge: 'recipes', perm: 'recipes' }]
  },
  {
    label: '商品与联盟',
    items: [
      { name: 'products', label: '商品管理', icon: 'Goods', perm: 'products' },
      { name: 'orders', label: '联盟订单与返利', icon: 'Tickets', badge: 'orders', perm: 'orders' },
      { name: 'withdrawals', label: '提现审核', icon: 'Wallet', badge: 'withdrawals', perm: 'withdrawals' }
    ]
  },
  {
    label: '系统',
    items: [
      { name: 'standards', label: '标准与配置', icon: 'Setting', perm: 'standards' },
      { name: 'audit', label: '审计日志', icon: 'Document', perm: 'audit' },
      { name: 'admins', label: '账号管理', icon: 'User', perm: 'admins' },
      { name: 'roles', label: '角色权限', icon: 'Lock', perm: 'roles' }
    ]
  }
]

const navGroups = computed(() => NAV_GROUPS
  .map((group) => ({ ...group, items: group.items.filter((item) => hasPerm(item.perm)) }))
  .filter((group) => group.items.length))

const adminName = computed(() => session.admin?.displayName || '运营')
const roleLabel = computed(() => roleLabelOf(session.admin))
const initial = computed(() => (adminName.value || '芽').slice(0, 1))
const todayLabel = computed(() => {
  const now = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}`
})

async function loadBadges() {
  try {
    const data = await api.dashboard()
    badges.recipes = data.stats.pendingRecipes + data.stats.needsInfoRecipes
    badges.withdrawals = data.stats.pendingWithdrawals
    badges.orders = data.stats.unattributedOrders
  } catch (e) {
    // 看板角标失败不阻塞页面
  }
}

function handleSearch() {
  const q = keyword.value.trim()
  if (!q) return
  router.push({ name: 'orders', query: { q } })
}

function onCommand(command) {
  if (command === 'logout') {
    clearSession()
    ElMessage.success('已退出登录')
    router.replace({ name: 'login' })
  }
}

onMounted(() => {
  loadBadges()
  // 刷新登录态：角色权限可能被超管调整，以服务端为准
  api.me().then((me) => setSession(session.token, me)).catch(() => {})
})
watch(() => route.name, loadBadges)
</script>
