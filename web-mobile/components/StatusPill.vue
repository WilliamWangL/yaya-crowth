<script setup lang="ts">
import { computed } from 'vue'
import { REBATE_STATUS } from '~/utils/constants'
import type { RebateStatus } from '~/types/api'

const props = defineProps<{ status: RebateStatus }>()
const meta = computed(() => REBATE_STATUS[props.status])
</script>

<template>
  <span v-if="meta" class="status-pill" :class="meta.className">{{ meta.label }}</span>
</template>
