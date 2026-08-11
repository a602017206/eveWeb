import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

import {
  claimStarterKit,
  fetchHoldCapacity,
  fetchHullCatalog,
  fetchInventory,
  fetchModuleCatalog,
  fetchStarterClaimed,
  fitModule,
  transferItem,
  unfitModule,
} from '../api/assets-api'
import type { FittedShip, HullDefinition, InventoryStack, ModuleDefinition, SlotType } from '../api/assets-types'
import { CelestialSeed } from './local-space-constants'

export const useAssetsStore = defineStore('assets', () => {
  const ownerId = ref('local-pilot')
  const hulls = ref<HullDefinition[]>([])
  const modules = ref<ModuleDefinition[]>([])
  const inventory = ref<InventoryStack[]>([])
  const fittedShip = ref<FittedShip | null>(null)
  const selectedHullId = ref('hull-frigate-yaohuan-01')
  const shipInstanceId = ref('local-ship-1')
  const structureId = ref(CelestialSeed.HOME_STATION_STRUCTURE as string)
  const starterClaimed = ref(false)
  const holdCapacity = ref<{
    volumeUsed: number
    volumeLimit: number
    massUsed: number
    massLimit: number
  } | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  const hangarContainer = computed(() => `HANGAR@${structureId.value}`)
  const holdContainer = computed(() => `HOLD@${shipInstanceId.value}`)

  const hangarStacks = computed(() =>
    inventory.value.filter((stack) => stack.containerId === hangarContainer.value || stack.containerId === 'HANGAR'),
  )
  const holdStacks = computed(() =>
    inventory.value.filter((stack) => stack.containerId === holdContainer.value || stack.containerId === 'HOLD'),
  )
  const holdModules = computed(() => holdStacks.value.filter((stack) => stack.itemId.startsWith('mod-')))

  async function loadCatalog(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      hulls.value = await fetchHullCatalog()
      modules.value = await fetchModuleCatalog()
      starterClaimed.value = await fetchStarterClaimed(ownerId.value)
    } catch {
      errorCode.value = 'assets.error.catalog'
      throw new Error('assets.error.catalog')
    } finally {
      busy.value = false
    }
  }

  async function refreshInventory(): Promise<void> {
    inventory.value = await fetchInventory(ownerId.value)
    try {
      holdCapacity.value = await fetchHoldCapacity({
        ownerId: ownerId.value,
        holdContainer: holdContainer.value,
        hullId: selectedHullId.value,
      })
    } catch {
      holdCapacity.value = null
    }
  }

  function setDockStructure(nextStructureId: string): void {
    structureId.value = nextStructureId
  }

  async function bootstrapStarterKit(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      await claimStarterKit({
        ownerId: ownerId.value,
        hangarContainer: hangarContainer.value,
        hullId: selectedHullId.value,
      })
      starterClaimed.value = true
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.bootstrap'
      throw new Error('assets.error.bootstrap')
    } finally {
      busy.value = false
    }
  }

  async function moveToHold(itemId: string, quantity = 1): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      await transferItem({
        ownerId: ownerId.value,
        fromContainer: hangarContainer.value,
        toContainer: holdContainer.value,
        itemId,
        quantity,
        hullId: selectedHullId.value,
      })
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.transfer'
      throw new Error('assets.error.transfer')
    } finally {
      busy.value = false
    }
  }

  async function moveToHangar(itemId: string, quantity = 1): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      await transferItem({
        ownerId: ownerId.value,
        fromContainer: holdContainer.value,
        toContainer: hangarContainer.value,
        itemId,
        quantity,
        hullId: selectedHullId.value,
      })
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.transfer'
      throw new Error('assets.error.transfer')
    } finally {
      busy.value = false
    }
  }

  async function fitBeamToHighZero(skills: string[]): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      const inHold = holdStacks.value.find((s) => s.itemId === 'mod-beam-t1')
      if (!inHold || inHold.quantity < 1) {
        await transferItem({
          ownerId: ownerId.value,
          fromContainer: hangarContainer.value,
          toContainer: holdContainer.value,
          itemId: 'mod-beam-t1',
          quantity: 1,
          hullId: selectedHullId.value,
        })
      }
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

  async function unfitSlot(slotType: SlotType, slotIndex: number): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      fittedShip.value = await unfitModule(shipInstanceId.value, {
        ownerId: ownerId.value,
        slotType,
        slotIndex,
      })
      await refreshInventory()
    } catch {
      errorCode.value = 'assets.error.unfit'
      throw new Error('assets.error.unfit')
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
    structureId,
    starterClaimed,
    holdCapacity,
    hangarContainer,
    holdContainer,
    hangarStacks,
    holdStacks,
    holdModules,
    busy,
    errorCode,
    loadCatalog,
    refreshInventory,
    setDockStructure,
    bootstrapStarterKit,
    moveToHold,
    moveToHangar,
    fitBeamToHighZero,
    unfitSlot,
  }
})
