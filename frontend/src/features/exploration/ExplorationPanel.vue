<script setup lang="ts">
import type { ScoutDemo } from '../../api/exploration-types'

defineProps<{
  scout: ScoutDemo | null
  busy?: boolean
}>()
</script>

<template>
  <section class="exploration" data-testid="exploration-panel">
    <h2>{{ $t('exploration.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('exploration.running') }}</p>
    <template v-else-if="scout">
      <p data-testid="exploration-summary">
        {{
          $t('exploration.scoutSummary', {
            skill: scout.trainedSkill,
            level: scout.skillLevel,
            progress: scout.scanProgress,
            type: scout.revealedType,
            invent: scout.invention,
            t2: scout.t2Blueprint,
          })
        }}
      </p>
      <p class="universe-shell__meta" data-testid="exploration-warp">
        {{ $t('exploration.warp', { coords: scout.warpCoordinates || '—' }) }}
      </p>
      <p class="universe-shell__meta">
        {{ $t('exploration.loot', { item: scout.hackLoot }) }}
      </p>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('exploration.empty') }}</p>
  </section>
</template>

<style scoped>
.exploration {
  margin-top: 1rem;
}
</style>
