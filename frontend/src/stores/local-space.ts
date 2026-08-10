import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import { dockLocal, fetchCelestials, fetchLocalState, undockLocal, warpLocal } from '../api/local-space-api'
import type { Celestial, PilotLocalState } from '../api/local-space-types'
import { CelestialSeed } from './local-space-constants'

export const useLocalSpaceStore = defineStore('localSpace', () => {
  const pilotId = ref('local-pilot')
  const celestials = ref<Celestial[]>([])
  const state = ref<PilotLocalState | null>(null)
  const selectedCelestialId = ref<string | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  const selectedCelestial = computed(
    () => celestials.value.find((c) => c.celestialId === selectedCelestialId.value) ?? null,
  )

  const isDocked = computed(() => state.value?.status === 'DOCKED')

  const dockableNearby = computed(() => {
    const selected = selectedCelestial.value
    if (!selected || !selected.services.includes('DOCKING')) {
      return null
    }
    return selected
  })

  async function bootstrap(preferredSystemId = CelestialSeed.HOME_SYSTEM): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      state.value = await fetchLocalState(pilotId.value, preferredSystemId)
      celestials.value = await fetchCelestials(state.value.systemId)
      selectedCelestialId.value =
        state.value.nearCelestialId ?? celestials.value.find((c) => c.services.includes('DOCKING'))?.celestialId ?? null
    } catch {
      errorCode.value = 'local.error.sync'
      throw new Error('local.error.sync')
    } finally {
      busy.value = false
    }
  }

  async function refreshCelestials(): Promise<void> {
    if (!state.value) {
      return
    }
    celestials.value = await fetchCelestials(state.value.systemId)
  }

  async function warpToSelected(): Promise<void> {
    if (!selectedCelestialId.value) {
      return
    }
    busy.value = true
    errorCode.value = null
    try {
      state.value = await warpLocal(pilotId.value, selectedCelestialId.value)
    } catch {
      errorCode.value = 'local.error.warp'
      throw new Error('local.error.warp')
    } finally {
      busy.value = false
    }
  }

  async function dockSelected(): Promise<void> {
    if (!selectedCelestialId.value) {
      return
    }
    busy.value = true
    errorCode.value = null
    try {
      state.value = await dockLocal(pilotId.value, selectedCelestialId.value)
    } catch {
      errorCode.value = 'local.error.dock'
      throw new Error('local.error.dock')
    } finally {
      busy.value = false
    }
  }

  async function undock(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      state.value = await undockLocal(pilotId.value)
    } catch {
      errorCode.value = 'local.error.undock'
      throw new Error('local.error.undock')
    } finally {
      busy.value = false
    }
  }

  async function afterSystemTransit(systemId: string): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      state.value = await fetchLocalState(pilotId.value, systemId)
      celestials.value = await fetchCelestials(systemId)
      selectedCelestialId.value = state.value.nearCelestialId
    } catch {
      errorCode.value = 'local.error.sync'
      throw new Error('local.error.sync')
    } finally {
      busy.value = false
    }
  }

  function selectCelestial(celestialId: string): void {
    selectedCelestialId.value = celestialId
  }

  return {
    pilotId,
    celestials,
    state,
    selectedCelestialId,
    selectedCelestial,
    isDocked,
    dockableNearby,
    busy,
    errorCode,
    bootstrap,
    refreshCelestials,
    warpToSelected,
    dockSelected,
    undock,
    afterSystemTransit,
    selectCelestial,
  }
})
