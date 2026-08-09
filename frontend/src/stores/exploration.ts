import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runScoutDemo } from '../api/exploration-api'
import type { ScoutDemo } from '../api/exploration-types'

export const useExplorationStore = defineStore('exploration', () => {
  const lastScout = ref<ScoutDemo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runScout(pilotId = 'local-pilot'): Promise<ScoutDemo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runScoutDemo({
        pilotId,
        commandId: `cmd-scout-${Date.now()}`,
      })
      lastScout.value = result
      return result
    } catch {
      errorCode.value = 'exploration.error.scout'
      throw new Error('exploration.error.scout')
    } finally {
      busy.value = false
    }
  }

  return { lastScout, busy, errorCode, runScout }
})
