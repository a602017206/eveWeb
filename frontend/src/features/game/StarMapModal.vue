<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'

import { createStarMapRenderer, type StarMapRenderer } from '../../renderer/star-map/createStarMapRenderer'
import { useNavigationStore } from '../../stores/navigation'
import { useUniverseStore } from '../../stores/universe'
import type { RouteProfile } from '../../api/navigation-api'

const emit = defineEmits<{
  close: []
  transited: [systemId: string]
}>()

const universe = useUniverseStore()
const navigation = useNavigationStore()
const { systems, links, selectedSystem, loading, errorCode, centerSystemId } = storeToRefs(universe)
const { route, routeProfile, selectedLinkMass, lastTransit, fuelUnits, busy, errorCode: navError } = storeToRefs(navigation)

const stageRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const profiles: RouteProfile[] = ['FASTEST', 'FUEL_SAVING', 'SAFE']
let renderer: StarMapRenderer | null = null
let resizeObserver: ResizeObserver | null = null

onMounted(async () => {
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
    if (systems.value.length === 0) {
      await universe.loadFullMap()
    }
    await navigation.syncLocation(centerSystemId.value)
  } catch {
    // banner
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

function onKey(event: KeyboardEvent): void {
  if (event.key === 'Escape') {
    emit('close')
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKey)
})
onUnmounted(() => {
  window.removeEventListener('keydown', onKey)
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
    /* keep */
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
    /* banner */
  }
}

async function jumpFirstHop(): Promise<void> {
  try {
    const result = await navigation.transitFirstHop()
    universe.setCenter(result.toSystemId)
    universe.selectSystem(result.toSystemId)
    await universe.loadSector(result.toSystemId, 2)
    emit('transited', result.toSystemId)
  } catch {
    /* banner */
  }
}
</script>

<template>
  <div class="starmap-modal" data-testid="starmap-modal" role="dialog" aria-modal="true">
    <div class="starmap-modal__panel">
      <header class="starmap-modal__header">
        <div>
          <p class="station-shell__kicker">{{ $t('starmap.kicker') }}</p>
          <h2>{{ $t('starmap.title') }}</h2>
        </div>
        <button class="entry-cta" type="button" data-testid="starmap-close" @click="emit('close')">
          {{ $t('starmap.close') }}
        </button>
      </header>

      <div class="starmap-modal__layout">
        <section ref="stageRef" class="starmap-modal__stage" data-testid="star-map-stage">
          <canvas ref="canvasRef" class="starmap-modal__canvas" data-testid="star-map-canvas" />
          <p v-if="loading || busy" class="universe-stage__banner">{{ $t('universe.map.loading') }}</p>
          <p v-if="errorCode || navError" class="universe-stage__banner universe-stage__banner--error">
            {{ $t(errorCode || navError || 'universe.error.sectorLoad') }}
          </p>
        </section>

        <aside class="starmap-modal__side" data-testid="system-panel">
          <div class="universe-hud__chip">
            <span>{{ $t('universe.map.center') }}</span>
            <strong>{{ centerSystemId }}</strong>
          </div>
          <div class="universe-hud__chip">
            <span>{{ $t('navigation.fuel') }}</span>
            <strong>{{ fuelUnits }}</strong>
          </div>

          <h3>{{ $t('universe.map.selectedTitle') }}</h3>
          <template v-if="selectedSystem">
            <p class="universe-panel__name">{{ $t(selectedSystem.nameKey) }}</p>
            <p>{{ $t('universe.map.security', { value: selectedSystem.security.toFixed(1) }) }}</p>
            <button class="entry-cta" type="button" data-testid="focus-system" @click="focusSelected">
              {{ $t('universe.map.focus') }}
            </button>
          </template>
          <p v-else class="universe-shell__meta">{{ $t('universe.map.emptySelection') }}</p>

          <h3>{{ $t('navigation.routeTitle') }}</h3>
          <label class="entry-label" for="route-profile-modal">{{ $t('navigation.profile') }}</label>
          <select id="route-profile-modal" v-model="routeProfile" class="entry-input" data-testid="route-profile">
            <option v-for="profile in profiles" :key="profile" :value="profile">
              {{ $t(`navigation.profiles.${profile}`) }}
            </option>
          </select>
          <button class="entry-cta" type="button" data-testid="plan-route" :disabled="!selectedSystem" @click="planToSelected">
            {{ $t('navigation.plan') }}
          </button>
          <template v-if="route">
            <p>{{ $t('navigation.hops', { count: route.hops }) }}</p>
            <p>{{ $t('navigation.fuelCost', { count: route.fuelCost }) }}</p>
            <button class="entry-cta" type="button" data-testid="transit-hop" @click="jumpFirstHop">
              {{ $t('navigation.transit') }}
            </button>
          </template>
          <p v-if="selectedLinkMass">
            {{ $t('navigation.massBand', { band: $t(`navigation.bands.${selectedLinkMass.band}`) }) }}
          </p>
          <p v-if="lastTransit" class="universe-shell__meta">
            {{ $t('navigation.lastTransit', { from: lastTransit.fromSystemId, to: lastTransit.toSystemId }) }}
          </p>
          <p class="universe-shell__meta">{{ $t('universe.map.count', { count: systems.length }) }}</p>
        </aside>
      </div>
    </div>
  </div>
</template>
