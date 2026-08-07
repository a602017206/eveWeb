import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useEconomyStore } from './economy'

describe('economy store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores trade and structure demo summaries', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn()
        .mockResolvedValueOnce({
          ok: true,
          json: async () => [{ structureClass: 'STANDARD', serviceSlots: 5, storageVolume: 50000, p0Services: ['DOCKING'] }],
        })
        .mockResolvedValueOnce({
          ok: true,
          json: async () => ({
            sellOrderId: 'ord-1',
            fills: 1,
            contractStatus: 'COMPLETED',
            sellerWallet: 860,
            buyerHangarAlloy: 5,
            sellerHangarAlloy: 8,
          }),
        })
        .mockResolvedValueOnce({
          ok: true,
          json: async () => ({
            structureId: 'str-1',
            status: 'ONLINE',
            systemId: 'sys-border-01',
            services: ['DOCKING', 'WAREHOUSE', 'REFINERY'],
          }),
        }),
    )

    const store = useEconomyStore()
    await store.loadStructures()
    expect(store.structureCatalog[0]?.structureClass).toBe('STANDARD')

    await store.runTradeDemo()
    expect(store.lastTrade?.fills).toBe(1)
    expect(store.lastTrade?.contractStatus).toBe('COMPLETED')

    await store.runAnchorDemo()
    expect(store.lastStructure?.status).toBe('ONLINE')
  })

  it('maps trade failure to i18n error code', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }))
    const store = useEconomyStore()
    await expect(store.runTradeDemo()).rejects.toThrow('economy.error.trade')
    expect(store.errorCode).toBe('economy.error.trade')
  })
})
