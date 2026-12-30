<script setup lang="ts">
defineProps<{
  items: { q: string, a: string }[]
  title?: string
}>()
</script>

<template>
  <section class="faq-block" aria-labelledby="faq-title">
    <div class="sec">
      <h2 id="faq-title" class="h3">{{ title || '常见问题' }}</h2>
    </div>
    <div class="faq">
      <details v-for="item in items" :key="item.q">
        <summary>{{ item.q }}</summary>
        <p>{{ item.a }}</p>
      </details>
    </div>
  </section>
</template>
