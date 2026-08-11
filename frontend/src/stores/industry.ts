import { defineStore } from 'pinia'
import { ref } from 'vue'

import {
  fetchBlueprintCatalog,
  fetchResourceNodes,
  runIndustryDemoPipeline,
  runMiningCycle,
  type MiningCycleResult,
} from '../api/industry-api'
import type {
  BlueprintDefinition,
  IndustryPipelineResult,
  ResourceNode,
} from '../api/industry-types'

export const useIndustryStore = defineStore('industry', () => {
  const blueprints = ref<BlueprintDefinition[]>([])
  const nodes = ref<ResourceNode[]>([])
  const lastPipeline = ref<IndustryPipelineResult | null>(null)
  const lastMine = ref<MiningCycleResult | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function loadCatalog(): Promise<void> {
    busy.value = true
    errorCode.value = null
    try {
      blueprints.value = await fetchBlueprintCatalog()
      nodes.value = await fetchResourceNodes()
    } catch {
      errorCode.value = 'industry.error.catalog'
      throw new Error('industry.error.catalog')
    } finally {
      busy.value = false
    }
  }

  async function runDemoPipeline(ownerId = 'local-pilot'): Promise<IndustryPipelineResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runIndustryDemoPipeline({
        ownerId,
        commandId: `cmd-industry-${Date.now()}`,
      })
      lastPipeline.value = result
      nodes.value = await fetchResourceNodes()
      return result
    } catch {
      errorCode.value = 'industry.error.pipeline'
      throw new Error('industry.error.pipeline')
    } finally {
      busy.value = false
    }
  }

  async function mineNode(input: {
    ownerId: string
    nodeId: string
    containerId: string
  }): Promise<MiningCycleResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runMiningCycle({
        ...input,
        cycles: 1,
        commandId: `mine-${Date.now()}`,
      })
      lastMine.value = result
      nodes.value = await fetchResourceNodes()
      return result
    } catch {
      errorCode.value = 'local.error.mine'
      throw new Error('local.error.mine')
    } finally {
      busy.value = false
    }
  }

  return {
    blueprints,
    nodes,
    lastPipeline,
    lastMine,
    busy,
    errorCode,
    loadCatalog,
    runDemoPipeline,
    mineNode,
  }
})
