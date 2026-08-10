import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useReleaseStore } from './release'

describe('release store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores release gate demo summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          performancePassed: true,
          performanceViolations: [],
          p2Unlocked: true,
          p3Unlocked: false,
          aiStatus: 'AI_DISABLED',
          aiAudits: 1,
        }),
      }),
    )
    const store = useReleaseStore()
    await store.runGatesDemo()
    expect(store.lastDemo?.performancePassed).toBe(true)
    expect(store.lastDemo?.aiStatus).toBe('AI_DISABLED')
  })
})
