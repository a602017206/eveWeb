import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useP2Store } from './p2'

describe('p2 store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores p2 escalation demo', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          p2Unlocked: true,
          deepNestedLinks: 4,
          ancientCore: 'ancient-core-t3',
          t3Hull: 'hull-t3-cruiser-yaohuan-01',
          t3Subsystems: 2,
          battlecruiser: 'hull-battlecruiser-yaohuan-01',
          battlecruiserMass: 12_000_000,
          capitalLocked: true,
        }),
      }),
    )
    const store = useP2Store()
    await store.runEscalation()
    expect(store.lastDemo?.t3Hull).toContain('t3')
    expect(store.lastDemo?.capitalLocked).toBe(true)
  })
})
