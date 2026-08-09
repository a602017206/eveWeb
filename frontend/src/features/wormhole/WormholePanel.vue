<script setup lang="ts">
import type { RiftDemo } from '../../api/wormhole-types'

defineProps<{
  rift: RiftDemo | null
  busy?: boolean
}>()
</script>

<template>
  <section class="wormhole" data-testid="wormhole-panel">
    <h2>{{ $t('wormhole.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('wormhole.running') }}</p>
    <template v-else-if="rift">
      <p data-testid="wormhole-summary">
        {{
          $t('wormhole.riftSummary', {
            systems: rift.wormholeSystems,
            active: rift.activeEntrances,
            dest: rift.discoveredTo,
            mass: rift.remainingMass,
          })
        }}
      </p>
      <p class="universe-shell__meta" data-testid="wormhole-sov">
        {{
          rift.sovereigntyDenied
            ? $t('wormhole.sovereigntyDenied')
            : $t('wormhole.sovereigntyUnexpected')
        }}
      </p>
      <p class="universe-shell__meta">
        {{ $t('wormhole.pirateDrop', { bp: rift.pirateBlueprint, part: rift.piratePart }) }}
      </p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('wormhole.empty') }}</p>
  </section>
</template>

<style scoped>
.wormhole {
  margin-top: 1rem;
}
</style>
