import { defineStore } from 'pinia'
import { ref } from 'vue'

import { resolveDemoCombat } from '../api/combat-api'
import type { CombatResult } from '../api/combat-types'

export const useCombatStore = defineStore('combat', () => {
  const lastResult = ref<CombatResult | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runDemo(commandId?: string): Promise<CombatResult> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await resolveDemoCombat({
        commandId: commandId ?? `cmd-demo-${Date.now()}`,
        seed: 42,
      })
      lastResult.value = result
      return result
    } catch {
      errorCode.value = 'combat.error.resolve'
      throw new Error('combat.error.resolve')
    } finally {
      busy.value = false
    }
  }

  function clear(): void {
    lastResult.value = null
    errorCode.value = null
  }

  return {
    lastResult,
    busy,
    errorCode,
    runDemo,
    clear,
  }
})
