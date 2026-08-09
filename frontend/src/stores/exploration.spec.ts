import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useExplorationStore } from './exploration'

describe('exploration store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores scout demo summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          trainedSkill: 'skill.probe',
          skillLevel: 1,
          scanProgress: 100,
          revealedType: 'DATA',
          warpCoordinates: '40.0,0.6,0.0',
          firstRevealAt: 25,
          hackLoot: 'datacore-electronics',
          invention: 'SUCCESS',
          t2Blueprint: 1,
          inventionSuccess: true,
        }),
      }),
    )
    const store = useExplorationStore()
    await store.runScout()
    expect(store.lastScout?.scanProgress).toBe(100)
    expect(store.lastScout?.invention).toBe('SUCCESS')
  })
})
