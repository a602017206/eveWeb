import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runRiftDemo } from '../api/wormhole-api'
import type { RiftDemo } from '../api/wormhole-types'

export const useWormholeStore = defineStore('wormhole', () => {
  const lastRift = ref<RiftDemo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runRift(pilotId = 'local-pilot'): Promise<RiftDemo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runRiftDemo({
        pilotId,
        commandId: `cmd-rift-${Date.now()}`,
      })
      lastRift.value = result
      return result
    } catch {
      errorCode.value = 'wormhole.error.rift'
      throw new Error('wormhole.error.rift')
    } finally {
      busy.value = false
    }
  }

  return { lastRift, busy, errorCode, runRift }
})
