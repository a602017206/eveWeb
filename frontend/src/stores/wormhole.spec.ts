import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useWormholeStore } from './wormhole'

describe('wormhole store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores rift demo summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          activeEntrances: 21,
          wormholeSystems: 10,
          discoveredTo: 'wh-shallow-01',
          remainingMass: 400,
          sovereigntyDenied: true,
          pirateBlueprint: 'bp-hull-pirate-hybrid-yt-01',
          piratePart: 'part-pirate-hybrid-core',
        }),
      }),
    )
    const store = useWormholeStore()
    await store.runRift()
    expect(store.lastRift?.wormholeSystems).toBe(10)
    expect(store.lastRift?.sovereigntyDenied).toBe(true)
  })
})
