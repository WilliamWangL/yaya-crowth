<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue'

const props = withDefaults(defineProps<{
  open: boolean
  title?: string
  closable?: boolean
}>(), {
  title: '',
  closable: true
})

const emit = defineEmits<{ close: [] }>()

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') emit('close')
}

watch(() => props.open, open => {
  if (import.meta.client) {
    document.body.style.overflow = open ? 'hidden' : ''
    if (open) window.addEventListener('keydown', onKeydown)
    else window.removeEventListener('keydown', onKeydown)
  }
}, { immediate: true })

onBeforeUnmount(() => {
  if (import.meta.client) {
    document.body.style.overflow = ''
    window.removeEventListener('keydown', onKeydown)
  }
})
</script>

<template>
  <div v-if="open" class="sheet-root" role="dialog" aria-modal="true" :aria-label="title || '操作面板'">
    <div class="dim" @click="emit('close')" />
    <section class="sheet">
      <div class="grab" />
      <header v-if="title" class="sheet-h">
        <h2 class="h3">{{ title }}</h2>
        <button v-if="closable" type="button" class="nav-btn" aria-label="关闭" @click="emit('close')">
          <BaseIcon name="close" tone="muted" :size="16" />
        </button>
      </header>
      <div class="sheet-body">
        <slot />
      </div>
      <footer v-if="$slots.footer" class="sheet-foot">
        <slot name="footer" />
      </footer>
    </section>
  </div>
</template>
