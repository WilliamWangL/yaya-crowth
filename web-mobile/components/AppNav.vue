<script setup lang="ts">
import { useRouter } from 'vue-router'

withDefaults(defineProps<{
  title?: string
  back?: boolean
  align?: 'center' | 'left'
}>(), {
  title: '',
  back: false,
  align: 'center'
})

const router = useRouter()

function goBack() {
  if (window.history.length > 1) {
    router.back()
    return
  }
  navigateTo('/')
}
</script>

<template>
  <header class="navbar">
    <div class="navbar-inner">
      <div class="nav-side">
        <button v-if="back" type="button" class="nav-btn" aria-label="返回上一页" @click="goBack">
          <BaseIcon name="back" tone="ink" :size="20" />
        </button>
        <slot v-else name="left" />
      </div>
      <!-- 顶栏标题用普通文本，页面正文保留唯一 h1，避免重复一级标题 -->
      <p :class="['nav-title', align === 'left' ? 'left' : '']">
        <slot name="title">{{ title }}</slot>
      </p>
      <div class="nav-side right">
        <slot name="right" />
      </div>
    </div>
    <slot name="below" />
  </header>
</template>
