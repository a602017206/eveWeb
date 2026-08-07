<script setup lang="ts">
import type { EconomyDemoResult, StructureDefinition, StructureDemoResult } from '../../api/economy-types'

defineProps<{
  catalog: StructureDefinition[]
  trade: EconomyDemoResult | null
  structure: StructureDemoResult | null
  busy?: boolean
}>()
</script>

<template>
  <section class="economy-panel" data-testid="economy-panel">
    <h2>{{ $t('economy.title') }}</h2>
    <p class="universe-shell__meta">
      {{ $t('economy.catalogSummary', { count: catalog.length }) }}
    </p>
    <p v-if="busy" class="universe-shell__meta">{{ $t('economy.running') }}</p>
    <template v-else>
      <p v-if="trade" data-testid="economy-trade">
        {{
          $t('economy.tradeSummary', {
            fills: trade.fills,
            status: trade.contractStatus,
            alloy: trade.buyerHangarAlloy,
          })
        }}
      </p>
      <p v-if="structure" data-testid="economy-structure">
        {{
          $t('economy.structureSummary', {
            status: structure.status,
            services: structure.services.length,
            system: structure.systemId,
          })
        }}
      </p>
      <p v-if="!trade && !structure" class="universe-shell__meta">{{ $t('economy.empty') }}</p>
    </template>
  </section>
</template>

<style scoped>
.economy-panel {
  margin-top: 1rem;
}
</style>
