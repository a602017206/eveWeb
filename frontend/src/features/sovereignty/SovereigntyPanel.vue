<script setup lang="ts">
import type { SovereigntyDemo } from '../../api/sovereignty-types'

defineProps<{
  claim: SovereigntyDemo | null
  busy?: boolean
}>()
</script>

<template>
  <section class="sovereignty" data-testid="sovereignty-panel">
    <h2>{{ $t('sovereignty.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('sovereignty.running') }}</p>
    <template v-else-if="claim">
      <p data-testid="sovereignty-summary">
        {{
          $t('sovereignty.claimSummary', {
            system: claim.systemId,
            status: claim.status,
            phase: claim.maintenancePhase,
            item: claim.uplinkItem,
            qty: claim.uplinkQty,
          })
        }}
      </p>
      <p class="universe-shell__meta">
        {{ $t('sovereignty.noFreeAssets', { isk: claim.grantedIsk }) }}
      </p>
      <p class="universe-shell__meta" data-testid="sovereignty-wh">
        {{
          claim.wormholeDenied
            ? $t('sovereignty.wormholeDenied')
            : $t('sovereignty.wormholeUnexpected')
        }}
      </p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('sovereignty.empty') }}</p>
  </section>
</template>

<style scoped>
.sovereignty {
  margin-top: 1rem;
}
</style>
