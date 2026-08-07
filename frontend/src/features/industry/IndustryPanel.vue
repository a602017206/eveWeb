<script setup lang="ts">
import type { IndustryPipelineResult, ResourceNode } from '../../api/industry-types'

defineProps<{
  blueprintsCount: number
  nodes: ResourceNode[]
  pipeline: IndustryPipelineResult | null
  busy?: boolean
}>()
</script>

<template>
  <section class="industry-panel" data-testid="industry-panel">
    <h2>{{ $t('industry.title') }}</h2>
    <p class="universe-shell__meta">
      {{ $t('industry.catalogSummary', { blueprints: blueprintsCount, nodes: nodes.length }) }}
    </p>
    <ul v-if="nodes.length" class="industry-panel__nodes" data-testid="industry-nodes">
      <li v-for="node in nodes" :key="node.nodeId">
        {{ node.nodeId }} · {{ node.oreItemId }} · {{ node.remaining }}/{{ node.richness }}
      </li>
    </ul>
    <p v-if="busy" class="universe-shell__meta">{{ $t('industry.running') }}</p>
    <template v-else-if="pipeline">
      <p data-testid="industry-pipeline">
        {{
          $t('industry.pipelineSummary', {
            ore: pipeline.mined.quantity,
            beam: pipeline.hangarBeam,
            events: pipeline.outboxEvents,
          })
        }}
      </p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('industry.empty') }}</p>
  </section>
</template>

<style scoped>
.industry-panel {
  margin-top: 1rem;
}

.industry-panel__nodes {
  margin: 0.4rem 0 0;
  padding-left: 1.1rem;
  max-height: 6rem;
  overflow: auto;
  font-size: 0.75rem;
  color: var(--text-muted, #9aa7b8);
}
</style>
