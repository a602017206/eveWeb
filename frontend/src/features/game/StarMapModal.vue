<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'

import {
  createStarMapRenderer,
  type StarMapRenderer,
  type StarMapViewState,
} from '../../renderer/star-map/createStarMapRenderer'
import { useLocalSpaceStore } from '../../stores/local-space'
import { useNavigationStore } from '../../stores/navigation'
import { useUniverseStore } from '../../stores/universe'
import type { RouteProfile } from '../../api/navigation-api'
import type { SystemNode } from '../../api/universe-types'

const emit = defineEmits<{
  close: []
  transited: [systemId: string]
}>()

const { t } = useI18n()
const universe = useUniverseStore()
const navigation = useNavigationStore()
const local = useLocalSpaceStore()
const { systems, links, selectedSystem, loading, errorCode, centerSystemId } = storeToRefs(universe)
const { route, routeProfile, selectedLinkMass, lastTransit, fuelUnits, busy, errorCode: navError } =
  storeToRefs(navigation)

const stageRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
const destinationSystemId = ref<string | null>(null)
const regionFilter = ref<string | 'ALL'>('ALL')
const profiles: RouteProfile[] = ['FASTEST', 'FUEL_SAVING', 'SAFE']
const regionTiers = ['CORE_HIGH', 'BORDER_HIGH', 'LOW', 'NULL', 'FAR'] as const

let renderer: StarMapRenderer | null = null
let resizeObserver: ResizeObserver | null = null

const pilotSystemId = computed(() => local.state?.systemId ?? centerSystemId.value)

const pilotSystem = computed(
  () => systems.value.find((system) => system.systemId === pilotSystemId.value) ?? null,
)

const destinationSystem = computed(
  () => systems.value.find((system) => system.systemId === destinationSystemId.value) ?? null,
)

const filteredSystems = computed(() => {
  if (regionFilter.value === 'ALL') {
    return systems.value
  }
  return systems.value.filter((system) => system.regionTier === regionFilter.value)
})

const systemsByRegion = computed(() => {
  const groups: { tier: string; items: SystemNode[] }[] = []
  for (const tier of regionTiers) {
    const items = filteredSystems.value
      .filter((system) => system.regionTier === tier)
      .slice()
      .sort((a, b) => t(a.nameKey).localeCompare(t(b.nameKey), 'zh-CN'))
    if (items.length > 0) {
      groups.push({ tier, items })
    }
  }
  return groups
})

const viewState = computed<StarMapViewState>(() => ({
  selectedSystemId: universe.selectedSystemId,
  pilotSystemId: pilotSystemId.value,
  destinationSystemId: destinationSystemId.value,
  routeSystemIds: route.value?.systemIds ?? [],
}))

const routeNames = computed(() => {
  if (!route.value) {
    return []
  }
  return route.value.systemIds.map((systemId) => {
    const system = systems.value.find((item) => item.systemId === systemId)
    return system ? t(system.nameKey) : systemId
  })
})

function refreshRenderer(): void {
  const visible =
    regionFilter.value === 'ALL'
      ? systems.value
      : systems.value.filter(
          (system) =>
            system.regionTier === regionFilter.value ||
            system.systemId === pilotSystemId.value ||
            system.systemId === destinationSystemId.value ||
            (route.value?.systemIds.includes(system.systemId) ?? false),
        )
  const visibleIds = new Set(visible.map((system) => system.systemId))
  const visibleLinks = links.value.filter(
    (link) => visibleIds.has(link.fromSystemId) && visibleIds.has(link.toSystemId),
  )
  renderer?.setData(visible, visibleLinks, viewState.value)
}

onMounted(async () => {
  if (canvasRef.value && stageRef.value) {
    try {
      renderer = createStarMapRenderer(
        canvasRef.value,
        ({ systemId }) => {
          universe.selectSystem(systemId)
        },
        (systemId) => {
          void setDestination(systemId)
        },
      )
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
    universe.setCenter(pilotSystemId.value)
    if (!universe.selectedSystemId) {
      universe.selectSystem(pilotSystemId.value)
    }
    refreshRenderer()
    const pilot = systems.value.find((system) => system.systemId === pilotSystemId.value)
    renderer?.focusSystem(pilot ?? null)
  } catch {
    // banner
  }
})

watch([systems, links, viewState, regionFilter], () => {
  refreshRenderer()
})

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

function focusCameraOn(system: SystemNode | null): void {
  if (!system) {
    return
  }
  universe.selectSystem(system.systemId)
  renderer?.focusSystem(system)
}

function locatePilot(): void {
  focusCameraOn(pilotSystem.value)
}

async function setDestination(systemId: string): Promise<void> {
  destinationSystemId.value = systemId
  universe.selectSystem(systemId)
  try {
    await navigation.loadRoute(pilotSystemId.value, systemId)
    if (navigation.route?.linkIds[0]) {
      await navigation.loadLinkMass(navigation.route.linkIds[0])
    }
    refreshRenderer()
  } catch {
    /* banner */
  }
}

async function setDestinationFromSelection(): Promise<void> {
  if (!selectedSystem.value) {
    return
  }
  await setDestination(selectedSystem.value.systemId)
}

async function jumpFirstHop(): Promise<void> {
  try {
    const result = await navigation.transitFirstHop()
    universe.setCenter(result.toSystemId)
    universe.selectSystem(result.toSystemId)
    destinationSystemId.value =
      route.value && route.value.systemIds[route.value.systemIds.length - 1] !== result.toSystemId
        ? route.value.systemIds[route.value.systemIds.length - 1]
        : destinationSystemId.value
    if (destinationSystemId.value && destinationSystemId.value !== result.toSystemId) {
      await navigation.loadRoute(result.toSystemId, destinationSystemId.value)
    } else {
      destinationSystemId.value = null
    }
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
          <p class="universe-shell__meta">{{ $t('starmap.hint') }}</p>
        </div>
        <button class="entry-cta" type="button" data-testid="starmap-close" @click="emit('close')">
          {{ $t('starmap.close') }}
        </button>
      </header>

      <div class="starmap-modal__legend" data-testid="starmap-legend">
        <span class="starmap-legend__you">{{ $t('starmap.legend.you') }}</span>
        <span class="starmap-legend__dest">{{ $t('starmap.legend.destination') }}</span>
        <span class="starmap-legend__route">{{ $t('starmap.legend.route') }}</span>
        <button
          v-for="tier in regionTiers"
          :key="tier"
          type="button"
          class="starmap-legend__tier"
          :class="{ 'starmap-legend__tier--active': regionFilter === tier }"
          :data-tier="tier"
          @click="regionFilter = regionFilter === tier ? 'ALL' : tier"
        >
          {{ $t(`universe.region.${tier}`) }}
        </button>
        <button
          type="button"
          class="starmap-legend__tier"
          :class="{ 'starmap-legend__tier--active': regionFilter === 'ALL' }"
          @click="regionFilter = 'ALL'"
        >
          {{ $t('starmap.legend.all') }}
        </button>
      </div>

      <div class="starmap-modal__layout">
        <section ref="stageRef" class="starmap-modal__stage" data-testid="star-map-stage">
          <canvas ref="canvasRef" class="starmap-modal__canvas" data-testid="star-map-canvas" />
          <p v-if="loading || busy" class="universe-stage__banner">{{ $t('universe.map.loading') }}</p>
          <p v-if="errorCode || navError" class="universe-stage__banner universe-stage__banner--error">
            {{ $t(errorCode || navError || 'universe.error.sectorLoad') }}
          </p>
        </section>

        <aside class="starmap-modal__side" data-testid="system-panel">
          <div class="universe-hud__chip" data-testid="starmap-here">
            <span>{{ $t('starmap.here') }}</span>
            <strong>{{ pilotSystem ? $t(pilotSystem.nameKey) : pilotSystemId }}</strong>
            <small v-if="pilotSystem">{{ $t(`universe.region.${pilotSystem.regionTier}`) }}</small>
          </div>
          <div class="universe-hud__chip">
            <span>{{ $t('navigation.fuel') }}</span>
            <strong>{{ fuelUnits }}</strong>
          </div>
          <button class="entry-cta" type="button" data-testid="starmap-locate" @click="locatePilot">
            {{ $t('starmap.locate') }}
          </button>

          <h3>{{ $t('starmap.destination') }}</h3>
          <p v-if="destinationSystem" class="universe-panel__name" data-testid="starmap-destination">
            {{ $t(destinationSystem.nameKey) }}
          </p>
          <p v-else class="universe-shell__meta">{{ $t('starmap.noDestination') }}</p>

          <h3>{{ $t('universe.map.selectedTitle') }}</h3>
          <template v-if="selectedSystem">
            <p class="universe-panel__name">{{ $t(selectedSystem.nameKey) }}</p>
            <p>{{ $t('universe.map.security', { value: selectedSystem.security.toFixed(1) }) }}</p>
            <p>{{ $t('universe.map.region', { tier: $t(`universe.region.${selectedSystem.regionTier}`) }) }}</p>
            <div class="station-actions">
              <button class="entry-cta" type="button" data-testid="starmap-focus" @click="focusCameraOn(selectedSystem)">
                {{ $t('starmap.focusCamera') }}
              </button>
              <button
                class="entry-cta"
                type="button"
                data-testid="starmap-set-dest"
                :disabled="selectedSystem.systemId === pilotSystemId"
                @click="setDestinationFromSelection"
              >
                {{ $t('starmap.setDestination') }}
              </button>
            </div>
          </template>
          <p v-else class="universe-shell__meta">{{ $t('starmap.emptySelection') }}</p>

          <h3>{{ $t('navigation.routeTitle') }}</h3>
          <label class="entry-label" for="route-profile-modal">{{ $t('navigation.profile') }}</label>
          <select id="route-profile-modal" v-model="routeProfile" class="entry-input" data-testid="route-profile">
            <option v-for="profile in profiles" :key="profile" :value="profile">
              {{ $t(`navigation.profiles.${profile}`) }}
            </option>
          </select>
          <template v-if="route">
            <p>{{ $t('navigation.hops', { count: route.hops }) }}</p>
            <p>{{ $t('navigation.fuelCost', { count: route.fuelCost }) }}</p>
            <ol class="starmap-route-list" data-testid="starmap-route">
              <li v-for="(name, index) in routeNames" :key="`${name}-${index}`">{{ name }}</li>
            </ol>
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

          <h3>{{ $t('starmap.systemList') }}</h3>
          <div class="starmap-system-list" data-testid="starmap-system-list">
            <section v-for="group in systemsByRegion" :key="group.tier">
              <h4>{{ $t(`universe.region.${group.tier}`) }}</h4>
              <button
                v-for="system in group.items"
                :key="system.systemId"
                type="button"
                class="starmap-system-list__item"
                :class="{
                  'is-here': system.systemId === pilotSystemId,
                  'is-dest': system.systemId === destinationSystemId,
                  'is-selected': system.systemId === selectedSystem?.systemId,
                }"
                @click="focusCameraOn(system)"
                @dblclick="setDestination(system.systemId)"
              >
                <span>{{ $t(system.nameKey) }}</span>
                <small>{{ system.security.toFixed(1) }}</small>
              </button>
            </section>
          </div>
          <p class="universe-shell__meta">{{ $t('universe.map.count', { count: systems.length }) }}</p>
        </aside>
      </div>
    </div>
  </div>
</template>
