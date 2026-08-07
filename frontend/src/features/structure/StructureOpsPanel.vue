<script setup lang="ts">
import type { StructureOpsDemo } from '../../api/structure-ops-types'
import { structurePortraitPath } from '../../assets/manifest/art-manifest'
import { onMounted, ref } from 'vue'

const props = defineProps<{
  ops: StructureOpsDemo | null
  busy?: boolean
}>()

const portraitOk = ref(false)
const portraitSrc = ref('')

onMounted(async () => {
  portraitSrc.value = structurePortraitPath('STANDARD')
  try {
    const response = await fetch(portraitSrc.value, { method: 'HEAD' })
    portraitOk.value = response.ok
  } catch {
    portraitOk.value = false
  }
})
</script>

<template>
  <section class="structure-ops" data-testid="structure-ops">
    <h2>{{ $t('structure.title') }}</h2>
    <img
      v-if="portraitOk"
      class="structure-ops__portrait"
      :src="portraitSrc"
      alt=""
      data-testid="structure-portrait"
    />
    <p v-if="busy" class="universe-shell__meta">{{ $t('structure.running') }}</p>
    <template v-else-if="ops">
      <p data-testid="structure-ops-summary">
        {{
          $t('structure.opsSummary', {
            status: ops.hullStatus,
            yard: ops.shipyardStatus,
            fuel: ops.fuel,
          })
        }}
      </p>
      <ul class="structure-ops__list">
        <li v-for="(service, index) in ops.services" :key="`${service.serviceType}-${index}`">
          {{ service.serviceType }} · {{ service.status }}
        </li>
      </ul>
    </template>
    <p v-else class="universe-shell__meta">{{ $t('structure.empty') }}</p>
  </section>
</template>

<style scoped>
.structure-ops {
  margin-top: 1rem;
}

.structure-ops__portrait {
  display: block;
  width: 100%;
  max-width: 12rem;
  margin: 0.4rem 0;
  border: 1px solid var(--line, rgba(215, 226, 236, 0.16));
}

.structure-ops__list {
  margin: 0.4rem 0 0;
  padding-left: 1.1rem;
  max-height: 7rem;
  overflow: auto;
  font-size: 0.75rem;
  color: var(--text-muted, #9aa7b8);
}
</style>
