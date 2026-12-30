<script setup lang="ts">
const props = defineProps<{ data: Record<string, unknown> | Record<string, unknown>[] }>()

const blocks = computed(() => (Array.isArray(props.data) ? props.data : [props.data]))

useHead({
  script: blocks.value.map(block => ({
    type: 'application/ld+json',
    innerHTML: JSON.stringify(block)
  }))
})
</script>

<template>
  <span hidden aria-hidden="true" />
</template>
