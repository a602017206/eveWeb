import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runStructureOpsDemo } from '../api/structure-ops-api'
import type { StructureOpsDemo } from '../api/structure-ops-types'

export const useStructureOpsStore = defineStore('structureOps', () => {
  const lastOps = ref<StructureOpsDemo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runOpsDemo(ownerId = 'local-pilot'): Promise<StructureOpsDemo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runStructureOpsDemo({
        ownerId,
        commandId: `cmd-ops-${Date.now()}`,
      })
      lastOps.value = result
      return result
    } catch {
      errorCode.value = 'structure.error.ops'
      throw new Error('structure.error.ops')
    } finally {
      busy.value = false
    }
  }

  return { lastOps, busy, errorCode, runOpsDemo }
})
