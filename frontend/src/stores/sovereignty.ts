import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runSovereigntyDemo } from '../api/sovereignty-api'
import type { SovereigntyDemo } from '../api/sovereignty-types'

export const useSovereigntyStore = defineStore('sovereignty', () => {
  const lastClaim = ref<SovereigntyDemo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runClaimDemo(fleetId = 'local-fleet'): Promise<SovereigntyDemo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runSovereigntyDemo({
        fleetId,
        commandId: `cmd-sov-${Date.now()}`,
      })
      lastClaim.value = result
      return result
    } catch {
      errorCode.value = 'sovereignty.error.claim'
      throw new Error('sovereignty.error.claim')
    } finally {
      busy.value = false
    }
  }

  return { lastClaim, busy, errorCode, runClaimDemo }
})
