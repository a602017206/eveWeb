import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import { fetchAllSystems, fetchSector } from '../api/universe-api'
import type { SectorView, SystemNode, TransitLink } from '../api/universe-types'

export const useUniverseStore = defineStore('universe', () => {
  const systems = ref<SystemNode[]>([])
  const links = ref<TransitLink[]>([])
  const centerSystemId = ref('sys-core-01')
  const selectedSystemId = ref<string | null>(null)
  const hops = ref(2)
  const loading = ref(false)
  const errorCode = ref<string | null>(null)
  const discoveredLinkIds = ref<string[]>([])

  const selectedSystem = computed(() =>
    systems.value.find((system) => system.systemId === selectedSystemId.value) ?? null,
  )

  function applySector(sector: SectorView): void {
    systems.value = sector.systems
    links.value = sector.links
    centerSystemId.value = sector.centerSystemId === 'ALL' ? centerSystemId.value : sector.centerSystemId
    if (selectedSystemId.value && !systems.value.some((system) => system.systemId === selectedSystemId.value)) {
      selectedSystemId.value = null
    }
  }

  async function loadSector(center = centerSystemId.value, nextHops = hops.value): Promise<void> {
    loading.value = true
    errorCode.value = null
    try {
      const sector = await fetchSector(center, nextHops, discoveredLinkIds.value)
      hops.value = nextHops
      applySector(sector)
    } catch {
      errorCode.value = 'universe.error.sectorLoad'
      throw new Error('universe.error.sectorLoad')
    } finally {
      loading.value = false
    }
  }

  async function loadFullMap(): Promise<void> {
    loading.value = true
    errorCode.value = null
    try {
      const overview = await fetchAllSystems()
      applySector({
        ...overview,
        centerSystemId: centerSystemId.value,
      })
    } catch {
      errorCode.value = 'universe.error.sectorLoad'
      throw new Error('universe.error.sectorLoad')
    } finally {
      loading.value = false
    }
  }

  function selectSystem(systemId: string | null): void {
    selectedSystemId.value = systemId
  }

  function setCenter(systemId: string): void {
    centerSystemId.value = systemId
  }

  /** 测试与离线注入用：不走网络。 */
  function hydrate(sector: SectorView): void {
    applySector(sector)
  }

  return {
    systems,
    links,
    centerSystemId,
    selectedSystemId,
    selectedSystem,
    hops,
    loading,
    errorCode,
    discoveredLinkIds,
    loadSector,
    loadFullMap,
    selectSystem,
    setCenter,
    hydrate,
  }
})
