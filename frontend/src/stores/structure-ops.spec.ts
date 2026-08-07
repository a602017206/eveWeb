import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useStructureOpsStore } from './structure-ops'

describe('structure ops store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores reinforcement pause demo summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          structureId: 'str-1',
          hullStatus: 'ONLINE',
          shipyardStatus: 'ACTIVE',
          fuel: 40,
          services: [{ serviceType: 'ASSEMBLY', status: 'PAUSED_REINFORCEMENT' }],
        }),
      }),
    )
    const store = useStructureOpsStore()
    await store.runOpsDemo()
    expect(store.lastOps?.services[0]?.status).toBe('PAUSED_REINFORCEMENT')
  })
})
