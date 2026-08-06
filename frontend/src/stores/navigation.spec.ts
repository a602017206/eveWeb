import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useNavigationStore } from './navigation'

describe('navigation store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('loads a route plan from the API', async () => {
    const fetcher = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => ({
        fromSystemId: 'sys-core-01',
        toSystemId: 'sys-border-01',
        profile: 'FASTEST',
        linkIds: ['link-gate-1001'],
        systemIds: ['sys-core-01', 'sys-border-01'],
        hops: 1,
        fuelCost: 5,
        averageSecurity: 0.7,
      }),
    })
    vi.stubGlobal('fetch', fetcher)

    const store = useNavigationStore()
    await store.loadRoute('sys-core-01', 'sys-border-01')
    expect(store.route?.hops).toBe(1)
    expect(store.routeSummary?.fuelCost).toBe(5)
    vi.unstubAllGlobals()
  })

  it('records transit failures without clearing an existing route', async () => {
    const store = useNavigationStore()
    store.route = {
      fromSystemId: 'sys-core-01',
      toSystemId: 'sys-border-01',
      profile: 'FASTEST',
      linkIds: ['link-gate-1001'],
      systemIds: ['sys-core-01', 'sys-border-01'],
      hops: 1,
      fuelCost: 5,
      averageSecurity: 0.7,
    }
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 409 }))
    await expect(store.transitFirstHop()).rejects.toThrow('navigation.error.transit')
    expect(store.route?.linkIds).toHaveLength(1)
    vi.unstubAllGlobals()
  })
})
