<script setup lang="ts">
import type { CombatResult } from '../../api/combat-types'

defineProps<{
  result: CombatResult | null
  busy?: boolean
}>()
</script>

<template>
  <section class="combat-timeline" data-testid="combat-timeline">
    <h2>{{ $t('combat.title') }}</h2>
    <p v-if="busy" class="universe-shell__meta">{{ $t('combat.resolving') }}</p>
    <template v-else-if="result">
      <p data-testid="combat-outcome">
        {{
          result.destroyed
            ? $t('combat.destroyed', { payout: result.insurancePayout, loot: result.loot.length })
            : $t('combat.survived', {
                shield: result.defender.shieldHp,
                armor: result.defender.armorHp,
                structure: result.defender.structureHp,
              })
        }}
      </p>
      <ol class="combat-timeline__list" data-testid="combat-log">
        <li v-for="(line, index) in result.log" :key="`${index}-${line}`">{{ line }}</li>
      </ol>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('combat.empty') }}</p>
  </section>
</template>

<style scoped>
.combat-timeline {
  margin-top: 1rem;
}

.combat-timeline__list {
  margin: 0.5rem 0 0;
  padding-left: 1.1rem;
  max-height: 12rem;
  overflow: auto;
  font-size: 0.75rem;
  line-height: 1.35;
  color: var(--text-muted, #9aa7b8);
}
</style>
