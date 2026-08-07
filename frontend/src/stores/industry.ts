import { defineStore } from 'pinia'
import { ref } from 'vue'

import {
  fetchBlueprintCatalog,
  fetchResourceNodes,
  runIndustryDemoPipeline,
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

  return {
    blueprints,
    nodes,
    lastPipeline,
    busy,
    errorCode,
    loadCatalog,
    runDemoPipeline,
  }
})
