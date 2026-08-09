<script setup lang="ts">
import type { ReleaseDemo } from '../../api/release-types'

defineProps<{
  demo: ReleaseDemo | null
  busy?: boolean
}>()
</script>

<template>
  <section class="release" data-testid="release-panel">
    <h2>{{ $t('release.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('release.running') }}</p>
    <template v-else-if="demo">
      <p data-testid="release-summary">
        {{
          $t('release.demoSummary', {
            perf: demo.performancePassed ? $t('release.pass') : $t('release.fail'),
            p2: demo.p2Unlocked ? $t('release.open') : $t('release.locked'),
            p3: demo.p3Unlocked ? $t('release.open') : $t('release.locked'),
            ai: demo.aiStatus,
          })
        }}
      </p>
      <p class="universe-shell__meta">{{ $t('release.audits', { count: demo.aiAudits }) }}</p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('release.empty') }}</p>
  </section>
</template>

<style scoped>
.release {
  margin-top: 1rem;
}
</style>
