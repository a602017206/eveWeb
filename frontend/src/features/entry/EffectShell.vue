<script setup lang="ts">
import { computed } from 'vue'

import { usePrefersReducedMotion } from '../../composables/usePrefersReducedMotion'

const props = defineProps<{
  /** 是否强制跳过特效（测试或低性能时可传 true）。 */
  forcePlain?: boolean
}>()

const reducedMotion = usePrefersReducedMotion()

function prefersCoarsePointer(): boolean {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false
  }
  return window.matchMedia('(pointer: coarse)').matches
}

const plain = computed(
  () => props.forcePlain === true || reducedMotion.value === true || prefersCoarsePointer(),
)
</script>

<template>
  <div class="effect-shell" :data-plain="plain ? 'true' : 'false'">
    <slot v-if="plain" name="plain">
      <slot />
    </slot>
    <slot v-else name="effect">
      <slot />
    </slot>
  </div>
</template>

<style scoped>
.effect-shell {
  width: 100%;
}
</style>
