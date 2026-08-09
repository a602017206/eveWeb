import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useSovereigntyStore } from './sovereignty'

describe('sovereignty store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores claim demo summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          systemId: 'sys-null-01',
          status: 'HELD',
          maintenancePhase: 'TAX_MARKET_OFF',
          grantedIsk: 0,
          uplinkItem: 'mat-planetary-industrial',
          uplinkQty: 25,
          wormholeDenied: true,
        }),
      }),
    )
    const store = useSovereigntyStore()
    await store.runClaimDemo()
    expect(store.lastClaim?.systemId).toBe('sys-null-01')
    expect(store.lastClaim?.grantedIsk).toBe(0)
    expect(store.lastClaim?.wormholeDenied).toBe(true)
  })
})
