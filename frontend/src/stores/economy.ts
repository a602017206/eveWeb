import { defineStore } from 'pinia'
import { ref } from 'vue'

import { fetchStructureCatalog, runEconomyDemo, runStructureDemo } from '../api/economy-api'
import type { EconomyDemoResult, StructureDefinition, StructureDemoResult } from '../api/economy-types'

export const useEconomyStore = defineStore('economy', () => {
  const structureCatalog = ref<StructureDefinition[]>([])
  const lastTrade = ref<EconomyDemoResult | null>(null)
  const lastStructure = ref<StructureDemoResult | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function loadStructures(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      structureCatalog.value = await fetchStructureCatalog()
    } catch {
      errorCode.value = 'economy.error.catalog'
      throw new Error('economy.error.catalog')
    } finally {
      busy.value = false
    }
  }

  async function runTradeDemo(ownerId = 'local-pilot'): Promise<EconomyDemoResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runEconomyDemo({
        ownerId,
        commandId: `cmd-economy-${Date.now()}`,
      })
      lastTrade.value = result
      return result
    } catch {
      errorCode.value = 'economy.error.trade'
      throw new Error('economy.error.trade')
    } finally {
      busy.value = false
    }
  }

  async function runAnchorDemo(ownerId = 'local-pilot'): Promise<StructureDemoResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runStructureDemo({
        ownerId,
        commandId: `cmd-structure-${Date.now()}`,
        structureClass: 'STANDARD',
      })
      lastStructure.value = result
      return result
    } catch {
      errorCode.value = 'economy.error.structure'
      throw new Error('economy.error.structure')
    } finally {
      busy.value = false
    }
  }

  return {
    structureCatalog,
    lastTrade,
    lastStructure,
    busy,
    errorCode,
    loadStructures,
    runTradeDemo,
    runAnchorDemo,
  }
})
