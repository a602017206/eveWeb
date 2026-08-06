<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { useRouter } from 'vue-router'

import { findCharacter, readEntrySession } from '../entry/session'
import { createStarMapRenderer, type StarMapRenderer } from '../../renderer/star-map/createStarMapRenderer'
import { useUniverseStore } from '../../stores/universe'

const router = useRouter()
const universe = useUniverseStore()
const { systems, links, selectedSystem, loading, errorCode, centerSystemId } = storeToRefs(universe)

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
  } catch {
    // errorCode 已由 store 写入，页面展示可读提示。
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
  } catch {
    // keep selected state; error banner handles messaging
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
    </header>

    <section ref="stageRef" class="universe-stage" data-testid="star-map-stage">
      <canvas ref="canvasRef" class="universe-stage__canvas" data-testid="star-map-canvas" />
      <p v-if="loading" class="universe-stage__banner">{{ $t('universe.map.loading') }}</p>
      <p v-if="errorCode" class="universe-stage__banner universe-stage__banner--error">
        {{ $t(errorCode) }}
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
      <p class="universe-shell__meta">{{ $t('universe.map.count', { count: systems.length }) }}</p>
    </aside>
  </main>
</template>
