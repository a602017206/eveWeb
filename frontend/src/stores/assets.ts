import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import {
  depositItem,
  fetchHullCatalog,
  fetchInventory,
  fetchModuleCatalog,
  fitModule,
} from '../api/assets-api'
import type { FittedShip, HullDefinition, InventoryStack, ModuleDefinition } from '../api/assets-types'

export const useAssetsStore = defineStore('assets', () => {
  const ownerId = ref('local-pilot')
  const hulls = ref<HullDefinition[]>([])
  const modules = ref<ModuleDefinition[]>([])
  const inventory = ref<InventoryStack[]>([])
  const fittedShip = ref<FittedShip | null>(null)
  const selectedHullId = ref('hull-frigate-yaohuan-01')
  const shipInstanceId = ref('local-ship-1')
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  const holdModules = computed(() =>
    inventory.value.filter((stack) => stack.containerId === 'HOLD' && stack.itemId.startsWith('mod-')),
  )

  async function loadCatalog(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      hulls.value = await fetchHullCatalog()
      modules.value = await fetchModuleCatalog()
    } catch {
      errorCode.value = 'assets.error.catalog'
      throw new Error('assets.error.catalog')
    } finally {
      busy.value = false
    }
  }

  async function refreshInventory(): Promise<void> {
    inventory.value = await fetchInventory(ownerId.value)
  }

  async function bootstrapStarterKit(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      await depositItem({
        ownerId: ownerId.value,
        containerId: 'HANGAR',
        itemId: selectedHullId.value,
        quantity: 1,
        blueprintOrConfigId: `bp-${selectedHullId.value}`,
      })
      await depositItem({
        ownerId: ownerId.value,
        containerId: 'HOLD',
        itemId: 'mod-beam-t1',
        quantity: 2,
        blueprintOrConfigId: 'bp-mod-beam-t1',
      })
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.bootstrap'
      throw new Error('assets.error.bootstrap')
    } finally {
      busy.value = false
    }
  }

  async function fitBeamToHighZero(skills: string[]): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      fittedShip.value = await fitModule(shipInstanceId.value, {
        ownerId: ownerId.value,
        hullId: selectedHullId.value,
        moduleId: 'mod-beam-t1',
        slotType: 'HIGH',
        slotIndex: 0,
        skills,
      })
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.fit'
      throw new Error('assets.error.fit')
    } finally {
      busy.value = false
    }
  }

  return {
    ownerId,
    hulls,
    modules,
    inventory,
    fittedShip,
    selectedHullId,
    shipInstanceId,
    busy,
    errorCode,
    holdModules,
    loadCatalog,
    refreshInventory,
    bootstrapStarterKit,
    fitBeamToHighZero,
  }
})
