<script setup lang="ts">
import type { P2Demo } from '../../api/p2-types'

defineProps<{
  demo: P2Demo | null
  busy?: boolean
}>()
</script>

<template>
  <section class="p2" data-testid="p2-panel">
    <h2>{{ $t('p2.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('p2.running') }}</p>
    <template v-else-if="demo">
      <p data-testid="p2-summary">
        {{
          $t('p2.demoSummary', {
            deep: demo.deepNestedLinks,
            core: demo.ancientCore,
            t3: demo.t3Hull,
            subs: demo.t3Subsystems,
            bc: demo.battlecruiser,
          })
        }}
      </p>
      <p class="universe-shell__meta">
        {{
          demo.capitalLocked
            ? $t('p2.capitalLocked')
            : $t('p2.capitalUnexpected')
        }}
      </p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('p2.empty') }}</p>
  </section>
</template>

<style scoped>
.p2 {
  margin-top: 1rem;
}
</style>
