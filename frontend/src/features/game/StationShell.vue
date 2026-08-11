<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'

import CombatTimeline from '../combat/CombatTimeline.vue'
import EconomyPanel from '../economy/EconomyPanel.vue'
import ExplorationPanel from '../exploration/ExplorationPanel.vue'
import IndustryPanel from '../industry/IndustryPanel.vue'
import P2Panel from '../p2/P2Panel.vue'
import ReleasePanel from '../release/ReleasePanel.vue'
import SovereigntyPanel from '../sovereignty/SovereigntyPanel.vue'
import StructureOpsPanel from '../structure/StructureOpsPanel.vue'
import WormholePanel from '../wormhole/WormholePanel.vue'
import { useAssetsStore } from '../../stores/assets'
import { useCombatStore } from '../../stores/combat'
import { useEconomyStore } from '../../stores/economy'
import { useExplorationStore } from '../../stores/exploration'
import { useIndustryStore } from '../../stores/industry'
import { useLocalSpaceStore } from '../../stores/local-space'
import { useP2Store } from '../../stores/p2'
import { useReleaseStore } from '../../stores/release'
import { useSovereigntyStore } from '../../stores/sovereignty'
import { useStructureOpsStore } from '../../stores/structure-ops'
import { useWormholeStore } from '../../stores/wormhole'

import { itemDisplayName } from './itemDisplayName'

const emit = defineEmits<{ undocked: [] }>()

type StationTab = 'hangar' | 'cargo' | 'market' | 'industry' | 'ops' | 'advanced'

const { t, te } = useI18n()
const tab = ref<StationTab>('hangar')
const local = useLocalSpaceStore()
const assets = useAssetsStore()
const combat = useCombatStore()
const economy = useEconomyStore()
const industry = useIndustryStore()
const structureOps = useStructureOpsStore()
const exploration = useExplorationStore()
const wormhole = useWormholeStore()
const sovereignty = useSovereigntyStore()
const release = useReleaseStore()
const p2 = useP2Store()

const { hangarStacks, holdStacks, fittedShip, busy: assetsBusy, starterClaimed, holdCapacity, hulls, modules } =
  storeToRefs(assets)

function labelOf(itemId: string): string {
  return itemDisplayName(t, te, itemId, hulls.value, modules.value)
}
const { lastResult: combatResult, busy: combatBusy } = storeToRefs(combat)
const {
  structureCatalog,
  lastTrade,
  lastStructure,
  busy: economyBusy,
} = storeToRefs(economy)
const {
  blueprints: industryBlueprints,
  nodes: industryNodes,
  lastPipeline,
  busy: industryBusy,
} = storeToRefs(industry)
const { lastOps, busy: opsBusy } = storeToRefs(structureOps)
const { lastScout, busy: scoutBusy } = storeToRefs(exploration)
const { lastRift, busy: riftBusy } = storeToRefs(wormhole)
const { lastClaim, busy: sovBusy } = storeToRefs(sovereignty)
const { lastDemo: releaseDemo, busy: releaseBusy } = storeToRefs(release)
const { lastDemo: p2Demo, busy: p2Busy } = storeToRefs(p2)

const tabs = computed(() => [
  { id: 'hangar' as const, label: t('station.tabs.hangar') },
  { id: 'cargo' as const, label: t('station.tabs.cargo') },
  { id: 'market' as const, label: t('station.tabs.market') },
  { id: 'industry' as const, label: t('station.tabs.industry') },
  { id: 'ops' as const, label: t('station.tabs.ops') },
  { id: 'advanced' as const, label: t('station.tabs.advanced') },
])

onMounted(async () => {
  if (local.state?.dockedStructureId) {
    assets.setDockStructure(local.state.dockedStructureId)
  }
  try {
    await assets.loadCatalog()
    await assets.refreshInventory()
    await industry.loadCatalog()
    await economy.loadStructures()
  } catch {
    // banners via stores
  }
})

watch(
  () => local.state?.dockedStructureId,
  (structureId) => {
    if (structureId) {
      assets.setDockStructure(structureId)
    }
  },
)

async function claimStarter(): Promise<void> {
  try {
    await assets.bootstrapStarterKit()
  } catch {
    /* store error */
  }
}

async function fitBeam(): Promise<void> {
  try {
    await assets.fitBeamToHighZero(['skill.frigate.yaohuan.1', 'skill.weapon.beam.1'])
  } catch {
    /* store error */
  }
}

async function unfitHigh0(): Promise<void> {
  try {
    await assets.unfitSlot('HIGH', 0)
  } catch {
    /* store error */
  }
}

async function toHold(itemId: string): Promise<void> {
  try {
    await assets.moveToHold(itemId, 1)
  } catch {
    /* store error */
  }
}

async function toHangar(itemId: string): Promise<void> {
  try {
    await assets.moveToHangar(itemId, 1)
  } catch {
    /* store error */
  }
}

async function leave(): Promise<void> {
  try {
    await local.undock()
    emit('undocked')
  } catch {
    /* store error */
  }
}
</script>

<template>
  <section class="station-shell" data-testid="station-shell">
    <header class="station-shell__header">
      <div>
        <p class="station-shell__kicker">{{ $t('station.kicker') }}</p>
        <h2>{{ $t('station.title') }}</h2>
      </div>
      <button class="entry-cta" type="button" data-testid="station-undock" @click="leave">
        {{ $t('station.undock') }}
      </button>
    </header>

    <nav class="station-shell__nav" aria-label="station modules">
      <button
        v-for="item in tabs"
        :key="item.id"
        class="station-shell__tab"
        type="button"
        :class="{ 'station-shell__tab--active': tab === item.id }"
        :data-testid="`station-tab-${item.id}`"
        @click="tab = item.id"
      >
        {{ item.label }}
      </button>
    </nav>

    <div class="station-shell__body">
      <section v-if="tab === 'hangar'" data-testid="station-hangar">
        <p class="universe-shell__meta">{{ $t('station.hangar.hint') }}</p>
        <div class="station-actions">
          <button
            class="entry-cta"
            type="button"
            data-testid="station-bootstrap"
            :disabled="assetsBusy || starterClaimed"
            @click="claimStarter"
          >
            {{ starterClaimed ? $t('station.hangar.claimed') : $t('station.hangar.claimOnce') }}
          </button>
          <button class="entry-cta" type="button" data-testid="station-fit" :disabled="assetsBusy" @click="fitBeam">
            {{ $t('assets.fitBeam') }}
          </button>
          <button class="entry-cta" type="button" data-testid="station-unfit" :disabled="assetsBusy" @click="unfitHigh0">
            {{ $t('station.hangar.unfit') }}
          </button>
        </div>
        <p v-if="fittedShip" data-testid="fitted-summary">
          {{ $t('assets.fitted', { count: fittedShip.modules.length, pg: fittedShip.usedPowerGrid }) }}
        </p>
        <ul class="station-list">
          <li v-for="stack in hangarStacks" :key="`${stack.containerId}-${stack.itemId}`">
            {{ labelOf(stack.itemId) }} × {{ stack.quantity }}
          </li>
        </ul>
      </section>

      <section v-else-if="tab === 'cargo'" data-testid="station-cargo">
        <p class="universe-shell__meta">{{ $t('station.cargo.hint') }}</p>
        <p v-if="holdCapacity" class="universe-shell__meta" data-testid="hold-capacity">
          {{
            $t('station.cargo.volume', {
              used: holdCapacity.volumeUsed.toFixed(1),
              limit: holdCapacity.volumeLimit.toFixed(0),
            })
          }}
          ·
          {{
            $t('station.cargo.mass', {
              used: holdCapacity.massUsed.toFixed(1),
              limit: holdCapacity.massLimit.toFixed(0),
            })
          }}
        </p>
        <div class="station-cargo-grid">
          <div>
            <h3>{{ $t('station.cargo.hangar') }}</h3>
            <ul class="station-list">
              <li v-for="stack in hangarStacks" :key="`h-${stack.itemId}`">
                <span>{{ labelOf(stack.itemId) }} × {{ stack.quantity }}</span>
                <button class="entry-cta entry-cta--small" type="button" @click="toHold(stack.itemId)">
                  {{ $t('station.cargo.toHold') }}
                </button>
              </li>
            </ul>
          </div>
          <div>
            <h3>{{ $t('station.cargo.hold') }}</h3>
            <ul class="station-list">
              <li v-for="stack in holdStacks" :key="`o-${stack.itemId}`">
                <span>{{ labelOf(stack.itemId) }} × {{ stack.quantity }}</span>
                <button class="entry-cta entry-cta--small" type="button" @click="toHangar(stack.itemId)">
                  {{ $t('station.cargo.toHangar') }}
                </button>
              </li>
            </ul>
          </div>
        </div>
      </section>

      <section v-else-if="tab === 'market'" data-testid="station-market">
        <p class="universe-shell__meta">{{ $t('station.market.hint') }}</p>
        <div class="station-actions">
          <button class="entry-cta" type="button" @click="economy.runTradeDemo()">{{ $t('economy.runTrade') }}</button>
          <button class="entry-cta" type="button" @click="economy.runAnchorDemo()">{{ $t('economy.runAnchor') }}</button>
        </div>
        <EconomyPanel :catalog="structureCatalog" :trade="lastTrade" :structure="lastStructure" :busy="economyBusy" />
      </section>

      <section v-else-if="tab === 'industry'" data-testid="station-industry">
        <p class="universe-shell__meta">{{ $t('station.industry.hint') }}</p>
        <button class="entry-cta" type="button" @click="industry.runDemoPipeline()">{{ $t('industry.runPipeline') }}</button>
        <IndustryPanel
          :blueprints-count="industryBlueprints.length"
          :nodes="industryNodes"
          :pipeline="lastPipeline"
          :busy="industryBusy"
        />
      </section>

      <section v-else-if="tab === 'ops'" data-testid="station-ops">
        <button class="entry-cta" type="button" @click="structureOps.runOpsDemo()">{{ $t('structure.runOps') }}</button>
        <StructureOpsPanel :ops="lastOps" :busy="opsBusy" />
      </section>

      <section v-else data-testid="station-advanced">
        <p class="universe-shell__meta">{{ $t('station.advanced.hint') }}</p>
        <div class="station-actions">
          <button class="entry-cta" type="button" @click="combat.runDemo()">{{ $t('combat.runDemo') }}</button>
          <button class="entry-cta" type="button" @click="exploration.runScout()">{{ $t('exploration.runScout') }}</button>
          <button class="entry-cta" type="button" @click="wormhole.runRift()">{{ $t('wormhole.runRift') }}</button>
          <button class="entry-cta" type="button" @click="sovereignty.runClaimDemo()">{{ $t('sovereignty.runClaim') }}</button>
          <button class="entry-cta" type="button" @click="release.runGatesDemo()">{{ $t('release.runDemo') }}</button>
          <button class="entry-cta" type="button" @click="p2.runEscalation()">{{ $t('p2.runDemo') }}</button>
        </div>
        <CombatTimeline :result="combatResult" :busy="combatBusy" />
        <ExplorationPanel :scout="lastScout" :busy="scoutBusy" />
        <WormholePanel :rift="lastRift" :busy="riftBusy" />
        <SovereigntyPanel :claim="lastClaim" :busy="sovBusy" />
        <ReleasePanel :demo="releaseDemo" :busy="releaseBusy" />
        <P2Panel :demo="p2Demo" :busy="p2Busy" />
      </section>
    </div>
  </section>
</template>
