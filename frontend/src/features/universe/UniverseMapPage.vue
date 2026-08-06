<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'

import { findCharacter, readEntrySession } from '../entry/session'
import { createStarMapRenderer, type StarMapRenderer } from '../../renderer/star-map/createStarMapRenderer'
import { useNavigationStore } from '../../stores/navigation'
import { useUniverseStore } from '../../stores/universe'
import type { RouteProfile } from '../../api/navigation-api'

const router = useRouter()
const universe = useUniverseStore()
const navigation = useNavigationStore()
const { systems, links, selectedSystem, loading, errorCode, centerSystemId } = storeToRefs(universe)
const { route, routeProfile, selectedLinkMass, lastTransit, fuelUnits, busy, errorCode: navError } = storeToRefs(navigation)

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
      <p v-if="loading || busy" class="universe-stage__banner">{{ $t('universe.map.loading') }}</p>
      <p v-if="errorCode || navError" class="universe-stage__banner universe-stage__banner--error">
        {{ $t(errorCode || navError || 'universe.error.sectorLoad') }}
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
      <p class="universe-shell__meta">{{ $t('universe.map.count', { count: systems.length }) }}</p>
    </aside>
  </main>
</template>
