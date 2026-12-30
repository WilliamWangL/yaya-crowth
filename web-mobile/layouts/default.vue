<script setup lang="ts">
const route = useRoute()
const TAB_PATHS = ['/', '/growth', '/food', '/shop', '/mine']
const showTab = computed(() => TAB_PATHS.includes(route.path))
</script>

<template>
  <!-- 保留 flex 传递：app-shell → layout-shell → layout-main → .page，保证短页面也能撑满视口 -->
  <div class="layout-shell">
    <div class="layout-main">
      <slot />
    </div>
    <SiteTabBar v-if="showTab" />
  </div>
</template>
