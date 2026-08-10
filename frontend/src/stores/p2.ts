import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runP2Demo } from '../api/p2-api'
import type { P2Demo } from '../api/p2-types'

export const useP2Store = defineStore('p2', () => {
  const lastDemo = ref<P2Demo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runEscalation(pilotId = 'local-pilot'): Promise<P2Demo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runP2Demo({
        pilotId,
        commandId: `cmd-p2-${Date.now()}`,
      })
      lastDemo.value = result
      return result
    } catch {
      errorCode.value = 'p2.error.demo'
      throw new Error('p2.error.demo')
    } finally {
      busy.value = false
    }
  }

  return { lastDemo, busy, errorCode, runEscalation }
})
