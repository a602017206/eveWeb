<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { storeToRefs } from 'pinia'

import { findCharacter, readEntrySession } from '../entry/session'
import { createLocalSpaceCanvas, type LocalSpaceCanvasApi } from './createLocalSpaceCanvas'
import StarMapModal from './StarMapModal.vue'
import StationShell from './StationShell.vue'
import { useLocalSpaceStore } from '../../stores/local-space'
import { useNavigationStore } from '../../stores/navigation'
import { useUniverseStore } from '../../stores/universe'
import { CelestialSeed } from '../../stores/local-space-constants'

const router = useRouter()
const route = useRoute()
const { t } = useI18n()
const local = useLocalSpaceStore()
const navigation = useNavigationStore()
const universe = useUniverseStore()

const { celestials, state, selectedCelestial, selectedCelestialId, isDocked, busy, errorCode } = storeToRefs(local)
const { fuelUnits } = storeToRefs(navigation)

const callsign = ref('')
const characterNameKey = ref('')
const mapOpen = ref(false)
const stageRef = ref<HTMLElement | null>(null)
const canvasRef = ref<HTMLCanvasElement | null>(null)
let canvasApi: LocalSpaceCanvasApi | null = null
let resizeObserver: ResizeObserver | null = null

const characterLabelKey = computed(() => characterNameKey.value || 'app.title')
const systemName = computed(() => {
  const systemId = state.value?.systemId
  if (!systemId) {
    return '—'
  }
  const found = universe.systems.find((s) => s.systemId === systemId)
  return found ? t(found.nameKey) : systemId
})

const labels = computed(() => {
  const map: Record<string, string> = {}
  for (const celestial of celestials.value) {
    map[celestial.celestialId] = t(celestial.nameKey)
  }
  return map
})

const statusLabel = computed(() => {
  if (!state.value) {
    return '—'
  }
  return t(`local.status.${state.value.status}`)
})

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
    canvasApi = createLocalSpaceCanvas(canvasRef.value, (celestialId) => {
      local.selectCelestial(celestialId)
    })
    resizeObserver = new ResizeObserver((entries) => {
      const entry = entries[0]
      if (!entry || !canvasApi) {
        return
      }
      canvasApi.resize(entry.contentRect.width, entry.contentRect.height)
    })
    resizeObserver.observe(stageRef.value)
  }

  try {
    await universe.loadFullMap()
    await local.bootstrap(CelestialSeed.HOME_SYSTEM)
    universe.setCenter(local.state?.systemId ?? CelestialSeed.HOME_SYSTEM)
    await navigation.syncLocation(local.state?.systemId ?? CelestialSeed.HOME_SYSTEM)
  } catch {
    // banners
  }

  if (route.query.map === '1') {
    mapOpen.value = true
  }
})

watch(
  [celestials, state, selectedCelestialId, labels],
  () => {
    canvasApi?.setScene(celestials.value, state.value, selectedCelestialId.value, labels.value)
  },
  { deep: true },
)

onUnmounted(() => {
  resizeObserver?.disconnect()
  canvasApi?.dispose()
  canvasApi = null
})

async function warp(): Promise<void> {
  try {
    await local.warpToSelected()
  } catch {
    /* banner */
  }
}

async function dock(): Promise<void> {
  try {
    await local.dockSelected()
  } catch {
    /* banner */
  }
}

async function onTransited(systemId: string): Promise<void> {
  mapOpen.value = false
  try {
    await local.afterSystemTransit(systemId)
    universe.setCenter(systemId)
  } catch {
    /* banner */
  }
}
</script>

<template>
  <main class="game-shell" data-testid="game-page">
    <header class="game-shell__top" data-testid="game-hud">
      <div>
        <h1 class="universe-shell__brand">{{ $t('app.title') }}</h1>
        <p class="universe-shell__meta">
          {{ $t('universe.map.pilot', { callsign, character: $t(characterLabelKey) }) }}
        </p>
      </div>
      <div class="universe-hud__chip">
        <span>{{ $t('local.system') }}</span>
        <strong>{{ systemName }}</strong>
      </div>
      <div class="universe-hud__chip">
        <span>{{ $t('navigation.fuel') }}</span>
        <strong>{{ fuelUnits }}</strong>
      </div>
      <div class="universe-hud__chip" data-testid="local-status">
        <span>{{ $t('local.statusLabel') }}</span>
        <strong>{{ statusLabel }}</strong>
      </div>
    </header>

    <section ref="stageRef" class="game-shell__stage" data-testid="local-space-stage">
      <canvas ref="canvasRef" class="game-shell__canvas" data-testid="local-space-canvas" />
      <p v-if="busy" class="universe-stage__banner">{{ $t('local.syncing') }}</p>
      <p v-if="errorCode" class="universe-stage__banner universe-stage__banner--error">{{ $t(errorCode) }}</p>

      <div v-if="selectedCelestial" class="game-shell__selection" data-testid="local-selection">
        <strong>{{ $t(selectedCelestial.nameKey) }}</strong>
        <span>{{ $t(`local.kind.${selectedCelestial.kind}`) }}</span>
      </div>
    </section>

    <footer class="game-shell__bottom" data-testid="game-actions">
      <button class="entry-cta" type="button" data-testid="local-warp" :disabled="!selectedCelestial || isDocked" @click="warp">
        {{ $t('local.actions.warp') }}
      </button>
      <button
        class="entry-cta"
        type="button"
        data-testid="local-dock"
        :disabled="!selectedCelestial || isDocked || !selectedCelestial.services.includes('DOCKING')"
        @click="dock"
      >
        {{ $t('local.actions.dock') }}
      </button>
      <button class="entry-cta" type="button" data-testid="open-starmap" @click="mapOpen = true">
        {{ $t('local.actions.starmap') }}
      </button>
    </footer>

    <StationShell v-if="isDocked" @undocked="() => undefined" />
    <StarMapModal v-if="mapOpen" @close="mapOpen = false" @transited="onTransited" />
  </main>
</template>
