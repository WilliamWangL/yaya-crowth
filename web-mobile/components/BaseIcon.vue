<script setup lang="ts">
import { computed } from 'vue'
import { resolveIcon } from '~/utils/icons'

const props = withDefaults(defineProps<{
  name: string
  tone?: string
  size?: number
  /** 有语义的图标（如按钮内）可传 alt，装饰性图标保持空 */
  alt?: string
}>(), {
  tone: 'ink',
  size: 20,
  alt: ''
})

const src = computed(() => resolveIcon(props.name, props.tone))
const style = computed(() => ({ width: `${props.size}px`, height: `${props.size}px` }))
</script>

<template>
  <img
    v-if="src"
    class="icon"
    :src="src"
    :style="style"
    :alt="alt"
    :aria-hidden="alt ? undefined : 'true'"
    decoding="async"
    loading="lazy"
  >
</template>
