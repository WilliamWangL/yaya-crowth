<script setup lang="ts">
import { computed } from 'vue'
import type { RouteLocationRaw } from 'vue-router'

interface TabItem {
  key: string
  label: string
  to: RouteLocationRaw
  icon: string
  match: (path: string) => boolean
}

const tabs: TabItem[] = [
  { key: 'home', label: '首页', to: '/', icon: 'home', match: p => p === '/' },
  { key: 'growth', label: '成长', to: '/growth', icon: 'growth', match: p => p.startsWith('/growth') },
  { key: 'food', label: '辅食', to: '/food', icon: 'bowl', match: p => p.startsWith('/food') },
  { key: 'shop', label: '好物', to: '/shop', icon: 'bag', match: p => p.startsWith('/shop') },
  { key: 'mine', label: '我的', to: '/mine', icon: 'user', match: p => p.startsWith('/mine') || p.startsWith('/rebate') || p.startsWith('/baby') }
]

const route = useRoute()
const current = computed(() => tabs.find(tab => tab.match(route.path))?.key || '')
</script>

<template>
  <nav class="tabbar" aria-label="主导航">
    <NuxtLink
      v-for="tab in tabs"
      :key="tab.key"
      :to="tab.to"
      class="t"
      :class="{ on: current === tab.key }"
      :aria-current="current === tab.key ? 'page' : undefined"
    >
      <BaseIcon :name="tab.icon" :tone="current === tab.key ? 'green' : 'muted'" :size="22" />
      <span>{{ tab.label }}</span>
    </NuxtLink>
  </nav>
</template>
