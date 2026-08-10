<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'

import { findCharacter, readEntrySession } from '../entry/session'
import { createStarMapRenderer, type StarMapRenderer } from '../../renderer/star-map/createStarMapRenderer'
import CombatTimeline from '../combat/CombatTimeline.vue'
import EconomyPanel from '../economy/EconomyPanel.vue'
import ExplorationPanel from '../exploration/ExplorationPanel.vue'
import IndustryPanel from '../industry/IndustryPanel.vue'
import StructureOpsPanel from '../structure/StructureOpsPanel.vue'
import SovereigntyPanel from '../sovereignty/SovereigntyPanel.vue'
import P2Panel from '../p2/P2Panel.vue'
import ReleasePanel from '../release/ReleasePanel.vue'
import WormholePanel from '../wormhole/WormholePanel.vue'
import { useAssetsStore } from '../../stores/assets'
import { useCombatStore } from '../../stores/combat'
import { useEconomyStore } from '../../stores/economy'
import { useExplorationStore } from '../../stores/exploration'
import { useIndustryStore } from '../../stores/industry'
import { useNavigationStore } from '../../stores/navigation'
import { useP2Store } from '../../stores/p2'
import { useReleaseStore } from '../../stores/release'
import { useSovereigntyStore } from '../../stores/sovereignty'
import { useStructureOpsStore } from '../../stores/structure-ops'
import { useUniverseStore } from '../../stores/universe'
import { useWormholeStore } from '../../stores/wormhole'
import type { RouteProfile } from '../../api/navigation-api'

const router = useRouter()
const universe = useUniverseStore()
const navigation = useNavigationStore()
const assets = useAssetsStore()
const { systems, links, selectedSystem, loading, errorCode, centerSystemId } = storeToRefs(universe)
const { route, routeProfile, selectedLinkMass, lastTransit, fuelUnits, busy, errorCode: navError } = storeToRefs(navigation)
const {
  hulls,
  holdModules,
  fittedShip,
  busy: assetsBusy,
  errorCode: assetsError,
} = storeToRefs(assets)
const combat = useCombatStore()
const { lastResult: combatResult, busy: combatBusy, errorCode: combatError } = storeToRefs(combat)
const industry = useIndustryStore()
const {
  blueprints: industryBlueprints,
  nodes: industryNodes,
  lastPipeline,
  busy: industryBusy,
  errorCode: industryError,
} = storeToRefs(industry)
const economy = useEconomyStore()
const {
  structureCatalog,
  lastTrade,
  lastStructure,
  busy: economyBusy,
  errorCode: economyError,
} = storeToRefs(economy)
const structureOps = useStructureOpsStore()
const { lastOps, busy: opsBusy, errorCode: opsError } = storeToRefs(structureOps)
const exploration = useExplorationStore()
const { lastScout, busy: scoutBusy, errorCode: scoutError } = storeToRefs(exploration)
const wormhole = useWormholeStore()
const { lastRift, busy: riftBusy, errorCode: riftError } = storeToRefs(wormhole)
const sovereignty = useSovereigntyStore()
const { lastClaim, busy: sovBusy, errorCode: sovError } = storeToRefs(sovereignty)
const release = useReleaseStore()
const { lastDemo: releaseDemo, busy: releaseBusy, errorCode: releaseError } = storeToRefs(release)
const p2 = useP2Store()
const { lastDemo: p2Demo, busy: p2Busy, errorCode: p2Error } = storeToRefs(p2)

const callsign = ref('')
const characterNameKey = ref('')
const characterLabelKey = computed(() => characterNameKey.value || 'app.title')
const centerSystem = computed(
  () => systems.value.find((system) => system.systemId === centerSystemId.value) ?? null,
)
const stageRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let renderer: StarMapRenderer | null = null
let resizeObserver: ResizeObserver | null = null

const profiles: RouteProfile[] = ['FASTEST', 'FUEL_SAVING', 'SAFE']

onMounted(async () => {
  const session = readEntrySession()
  if (!session?.characterId) {
    void router.replace({ name: 'login' })
    return
  }
  const character = findCharacter(session.characterId)
  if (!character) {
    void router.replace({ name: 'characters' })
    return
  }
  callsign.value = session.callsign
  characterNameKey.value = character.nameKey

  if (canvasRef.value && stageRef.value) {
    try {
      renderer = createStarMapRenderer(canvasRef.value, ({ systemId }) => {
        universe.selectSystem(systemId)
      })
      resizeObserver = new ResizeObserver((entries) => {
        const entry = entries[0]
        if (!entry || !renderer) {
          return
        }
        renderer.resize(entry.contentRect.width, entry.contentRect.height)
      })
      resizeObserver.observe(stageRef.value)
    } catch {
      errorCode.value = 'universe.error.sectorLoad'
    }
  }

  try {
    await universe.loadFullMap()
    await navigation.syncLocation(centerSystemId.value)
    await assets.loadCatalog()
    await industry.loadCatalog()
    await economy.loadStructures()
  } catch {
    // errorCode 已由 store 写入
  }
})

watch(
  [systems, links, () => universe.selectedSystemId],
  () => {
    renderer?.setData(systems.value, links.value, universe.selectedSystemId)
  },
  { deep: true },
)

onUnmounted(() => {
  resizeObserver?.disconnect()
  renderer?.dispose()
  renderer = null
})

async function focusSelected(): Promise<void> {
  if (!selectedSystem.value) {
    return
  }
  universe.setCenter(selectedSystem.value.systemId)
  try {
    await universe.loadSector(selectedSystem.value.systemId, 2)
    await navigation.syncLocation(selectedSystem.value.systemId)
  } catch {
    // keep selected state
  }
}

async function planToSelected(): Promise<void> {
  if (!selectedSystem.value) {
    return
  }
  try {
    await navigation.loadRoute(centerSystemId.value, selectedSystem.value.systemId)
    if (navigation.route?.linkIds[0]) {
      await navigation.loadLinkMass(navigation.route.linkIds[0])
    }
  } catch {
    // navError banner
  }
}

async function jumpFirstHop(): Promise<void> {
  try {
    const result = await navigation.transitFirstHop()
    universe.setCenter(result.toSystemId)
    universe.selectSystem(result.toSystemId)
    await universe.loadSector(result.toSystemId, 2)
  } catch {
    // navError banner
  }
}

async function bootstrapShip(): Promise<void> {
  try {
    await assets.bootstrapStarterKit()
  } catch {
    // assetsError banner
  }
}

async function fitStarterBeam(): Promise<void> {
  try {
    await assets.fitBeamToHighZero(['skill.frigate.yaohuan.1', 'skill.weapon.beam.1'])
  } catch {
    // assetsError banner
  }
}

async function runCombatDemo(): Promise<void> {
  try {
    await combat.runDemo()
  } catch {
    // combatError banner
  }
}

async function runIndustryPipeline(): Promise<void> {
  try {
    await industry.runDemoPipeline()
  } catch {
    // industryError banner
  }
}

async function runTradeDemo(): Promise<void> {
  try {
    await economy.runTradeDemo()
  } catch {
    // economyError banner
  }
}

async function runAnchorDemo(): Promise<void> {
  try {
    await economy.runAnchorDemo()
  } catch {
    // economyError banner
  }
}

async function runStructureOpsDemo(): Promise<void> {
  try {
    await structureOps.runOpsDemo()
  } catch {
    // opsError banner
  }
}

async function runScoutDemo(): Promise<void> {
  try {
    await exploration.runScout()
  } catch {
    // scoutError banner
  }
}

async function runRiftDemo(): Promise<void> {
  try {
    await wormhole.runRift()
  } catch {
    // riftError banner
  }
}

async function runSovereigntyDemo(): Promise<void> {
  try {
    await sovereignty.runClaimDemo()
  } catch {
    // sovError banner
  }
}

async function runReleaseDemo(): Promise<void> {
  try {
    await release.runGatesDemo()
  } catch {
    // releaseError banner
  }
}

async function runP2Demo(): Promise<void> {
  try {
    await p2.runEscalation()
  } catch {
    // p2Error banner
  }
}
</script>

<template>
  <main class="universe-shell" data-testid="universe-page">
    <header class="universe-hud universe-hud--top" data-testid="universe-hud">
      <div>
        <h1 class="universe-shell__brand">{{ $t('app.title') }}</h1>
        <p class="universe-shell__meta">
          {{ $t('universe.map.pilot', { callsign, character: $t(characterLabelKey) }) }}
        </p>
      </div>
      <div class="universe-hud__chip">
        <span>{{ $t('universe.map.center') }}</span>
        <strong>{{ centerSystem ? $t(centerSystem.nameKey) : centerSystemId }}</strong>
      </div>
      <div class="universe-hud__chip">
        <span>{{ $t('navigation.fuel') }}</span>
        <strong>{{ fuelUnits }}</strong>
      </div>
    </header>

    <section ref="stageRef" class="universe-stage" data-testid="star-map-stage">
      <canvas ref="canvasRef" class="universe-stage__canvas" data-testid="star-map-canvas" />
      <p v-if="loading || busy || assetsBusy || combatBusy || industryBusy || economyBusy || opsBusy || scoutBusy || riftBusy || sovBusy || releaseBusy || p2Busy" class="universe-stage__banner">{{ $t('universe.map.loading') }}</p>
      <p v-if="errorCode || navError || assetsError || combatError || industryError || economyError || opsError || scoutError || riftError || sovError || releaseError || p2Error" class="universe-stage__banner universe-stage__banner--error">
        {{ $t(errorCode || navError || assetsError || combatError || industryError || economyError || opsError || scoutError || riftError || sovError || releaseError || p2Error || 'universe.error.sectorLoad') }}
      </p>
    </section>

    <aside class="universe-hud universe-hud--side" data-testid="system-panel">
      <h2>{{ $t('universe.map.selectedTitle') }}</h2>
      <template v-if="selectedSystem">
        <p class="universe-panel__name">{{ $t(selectedSystem.nameKey) }}</p>
        <p>{{ $t('universe.map.security', { value: selectedSystem.security.toFixed(1) }) }}</p>
        <p>{{ $t('universe.map.region', { tier: $t(`universe.region.${selectedSystem.regionTier}`) }) }}</p>
        <button class="entry-cta" type="button" data-testid="focus-system" @click="focusSelected">
          {{ $t('universe.map.focus') }}
        </button>
      </template>
      <p v-else class="universe-shell__meta">{{ $t('universe.map.emptySelection') }}</p>

      <h2>{{ $t('navigation.routeTitle') }}</h2>
      <label class="entry-label" for="route-profile">{{ $t('navigation.profile') }}</label>
      <select id="route-profile" v-model="routeProfile" class="entry-input" data-testid="route-profile">
        <option v-for="profile in profiles" :key="profile" :value="profile">
          {{ $t(`navigation.profiles.${profile}`) }}
        </option>
      </select>
      <button
        class="entry-cta"
        type="button"
        data-testid="plan-route"
        :disabled="!selectedSystem"
        @click="planToSelected"
      >
        {{ $t('navigation.plan') }}
      </button>
      <template v-if="route">
        <p>{{ $t('navigation.hops', { count: route.hops }) }}</p>
        <p>{{ $t('navigation.fuelCost', { count: route.fuelCost }) }}</p>
        <p>{{ $t('navigation.avgSecurity', { value: route.averageSecurity.toFixed(2) }) }}</p>
        <button class="entry-cta" type="button" data-testid="transit-hop" @click="jumpFirstHop">
          {{ $t('navigation.transit') }}
        </button>
      </template>
      <template v-if="selectedLinkMass">
        <p data-testid="mass-band">
          {{ $t('navigation.massBand', { band: $t(`navigation.bands.${selectedLinkMass.band}`) }) }}
        </p>
        <p>{{ $t('navigation.massRemaining', { value: selectedLinkMass.remainingMass }) }}</p>
      </template>
      <p v-if="lastTransit" class="universe-shell__meta">
        {{ $t('navigation.lastTransit', { from: lastTransit.fromSystemId, to: lastTransit.toSystemId }) }}
      </p>

      <h2>{{ $t('assets.title') }}</h2>
      <p class="universe-shell__meta">{{ $t('assets.catalogSummary', { hulls: hulls.length, modules: holdModules.length }) }}</p>
      <button class="entry-cta" type="button" data-testid="bootstrap-ship" @click="bootstrapShip">
        {{ $t('assets.bootstrap') }}
      </button>
      <button class="entry-cta" type="button" data-testid="fit-beam" @click="fitStarterBeam">
        {{ $t('assets.fitBeam') }}
      </button>
      <p v-if="fittedShip" data-testid="fitted-summary">
        {{ $t('assets.fitted', { count: fittedShip.modules.length, pg: fittedShip.usedPowerGrid }) }}
      </p>

      <button class="entry-cta" type="button" data-testid="combat-demo" @click="runCombatDemo">
        {{ $t('combat.runDemo') }}
      </button>
      <CombatTimeline :result="combatResult" :busy="combatBusy" />

      <button class="entry-cta" type="button" data-testid="industry-pipeline" @click="runIndustryPipeline">
        {{ $t('industry.runPipeline') }}
      </button>
      <IndustryPanel
        :blueprints-count="industryBlueprints.length"
        :nodes="industryNodes"
        :pipeline="lastPipeline"
        :busy="industryBusy"
      />

      <button class="entry-cta" type="button" data-testid="economy-trade" @click="runTradeDemo">
        {{ $t('economy.runTrade') }}
      </button>
      <button class="entry-cta" type="button" data-testid="economy-anchor" @click="runAnchorDemo">
        {{ $t('economy.runAnchor') }}
      </button>
      <EconomyPanel
        :catalog="structureCatalog"
        :trade="lastTrade"
        :structure="lastStructure"
        :busy="economyBusy"
      />

      <button class="entry-cta" type="button" data-testid="structure-ops" @click="runStructureOpsDemo">
        {{ $t('structure.runOps') }}
      </button>
      <StructureOpsPanel :ops="lastOps" :busy="opsBusy" />

      <button class="entry-cta" type="button" data-testid="exploration-scout" @click="runScoutDemo">
        {{ $t('exploration.runScout') }}
      </button>
      <ExplorationPanel :scout="lastScout" :busy="scoutBusy" />

      <button class="entry-cta" type="button" data-testid="wormhole-rift" @click="runRiftDemo">
        {{ $t('wormhole.runRift') }}
      </button>
      <WormholePanel :rift="lastRift" :busy="riftBusy" />

      <button class="entry-cta" type="button" data-testid="sovereignty-claim" @click="runSovereigntyDemo">
        {{ $t('sovereignty.runClaim') }}
      </button>
      <SovereigntyPanel :claim="lastClaim" :busy="sovBusy" />

      <button class="entry-cta" type="button" data-testid="release-gates" @click="runReleaseDemo">
        {{ $t('release.runDemo') }}
      </button>
      <ReleasePanel :demo="releaseDemo" :busy="releaseBusy" />

      <button class="entry-cta" type="button" data-testid="p2-escalation" @click="runP2Demo">
        {{ $t('p2.runDemo') }}
      </button>
      <P2Panel :demo="p2Demo" :busy="p2Busy" />

      <p class="universe-shell__meta">{{ $t('universe.map.count', { count: systems.length }) }}</p>
    </aside>
  </main>
</template>
