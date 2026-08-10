import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useLocalSpaceStore } from './local-space'

describe('local space store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('bootstraps pilot state and celestials', async () => {
    const fetcher = vi
      .fn()
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          pilotId: 'local-pilot',
          systemId: 'sys-core-01',
          status: 'IN_SPACE',
          x: 20,
          y: 10,
          nearCelestialId: 'cel-station-sys-core-01',
          dockedStructureId: null,
          activeShipId: 'local-ship-1',
        }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [
          {
            celestialId: 'cel-station-sys-core-01',
            systemId: 'sys-core-01',
            kind: 'STATION',
            nameKey: 'local.celestial.station.harbor',
            x: 0,
            y: 0,
            structureId: 'station-core-01',
            resourceNodeId: null,
            services: ['DOCKING'],
          },
        ],
      })
    vi.stubGlobal('fetch', fetcher)

    const store = useLocalSpaceStore()
    await store.bootstrap('sys-core-01')
    expect(store.state?.systemId).toBe('sys-core-01')
    expect(store.celestials).toHaveLength(1)
    vi.unstubAllGlobals()
  })
})
