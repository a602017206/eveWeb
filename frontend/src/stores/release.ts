import { defineStore } from 'pinia'
import { ref } from 'vue'

import { runReleaseDemo } from '../api/release-api'
import type { ReleaseDemo } from '../api/release-types'

export const useReleaseStore = defineStore('release', () => {
  const lastDemo = ref<ReleaseDemo | null>(null)
  const busy = ref(false)
  const errorCode = ref<string | null>(null)

  async function runGatesDemo(): Promise<ReleaseDemo> {
    busy.value = true
    errorCode.value = null
    try {
      const result = await runReleaseDemo({})
      lastDemo.value = result
      return result
    } catch {
      errorCode.value = 'release.error.demo'
      throw new Error('release.error.demo')
    } finally {
      busy.value = false
    }
  }

  return { lastDemo, busy, errorCode, runGatesDemo }
})
