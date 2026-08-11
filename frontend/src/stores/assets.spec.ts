import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useAssetsStore } from './assets'

describe('assets store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('loads hull and module catalogs', async () => {
    const fetcher = vi.fn()
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [{ hullId: 'hull-frigate-yaohuan-01' }],
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [{ moduleId: 'mod-beam-t1' }],
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ claimed: false }),
      })
    vi.stubGlobal('fetch', fetcher)

    const store = useAssetsStore()
    await store.loadCatalog()
    expect(store.hulls).toHaveLength(1)
    expect(store.modules).toHaveLength(1)
    expect(store.starterClaimed).toBe(false)
    vi.unstubAllGlobals()
  })

  it('records fit failures', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 409 }))
    const store = useAssetsStore()
    await expect(store.fitBeamToHighZero(['skill.frigate.yaohuan.1'])).rejects.toThrow('assets.error.fit')
    expect(store.errorCode).toBe('assets.error.fit')
    vi.unstubAllGlobals()
  })
})
