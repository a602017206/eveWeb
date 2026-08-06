import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useUniverseStore } from './universe'
import type { SectorView } from '../api/universe-types'

const sampleSector: SectorView = {
  centerSystemId: 'sys-core-01',
  hops: 1,
  systems: [
    {
      systemId: 'sys-core-01',
      nameKey: 'universe.system.core01',
      security: 0.8,
      regionTier: 'CORE_HIGH',
      x: 1,
      y: 0,
      z: 0,
      marketType: 'REGIONAL',
      buildingPermit: true,
      sovereigntyEligible: false,
      tags: ['TRADE_HUB'],
    },
    {
      systemId: 'sys-core-02',
      nameKey: 'universe.system.core02',
      security: 0.9,
      regionTier: 'CORE_HIGH',
      x: 2,
      y: 1,
      z: 0,
      marketType: 'REGIONAL',
      buildingPermit: true,
      sovereigntyEligible: false,
      tags: [],
    },
  ],
  links: [
    {
      linkId: 'link-gate-0001',
      fromSystemId: 'sys-core-01',
      toSystemId: 'sys-core-02',
      linkType: 'GATE',
      visibility: 'PUBLIC',
      shipClassCap: 'BATTLESHIP',
      singleMassCap: 50_000_000,
      remainingMass: 50_000_000,
      stability: 1,
    },
  ],
}

describe('universe store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('hydrates sector systems and selects a system', () => {
    const store = useUniverseStore()
    store.hydrate(sampleSector)
    expect(store.systems).toHaveLength(2)
    expect(store.links).toHaveLength(1)
    store.selectSystem('sys-core-02')
    expect(store.selectedSystem?.systemId).toBe('sys-core-02')
  })

  it('loads a sector through the API client', async () => {
    const fetcher = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => sampleSector,
    })
    vi.stubGlobal('fetch', fetcher)

    const store = useUniverseStore()
    await store.loadSector('sys-core-01', 1)

    expect(fetcher).toHaveBeenCalled()
    expect(store.systems).toHaveLength(2)
    expect(store.centerSystemId).toBe('sys-core-01')
    vi.unstubAllGlobals()
  })

  it('records a load error without mutating systems', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }))
    const store = useUniverseStore()
    store.hydrate(sampleSector)

    await expect(store.loadSector('sys-core-01', 1)).rejects.toThrow('universe.error.sectorLoad')
    expect(store.errorCode).toBe('universe.error.sectorLoad')
    expect(store.systems).toHaveLength(2)
    vi.unstubAllGlobals()
  })
})
