import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useIndustryStore } from './industry'

describe('industry store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('loads catalog and stores demo pipeline summary', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn()
        .mockResolvedValueOnce({
          ok: true,
          json: async () => [{ blueprintTypeId: 'bp-mod-beam-t1', outputItemId: 'mod-beam-t1' }],
        })
        .mockResolvedValueOnce({
          ok: true,
          json: async () => [{ nodeId: 'belt-core-01', oreItemId: 'ore-iron-crystal', remaining: 500, richness: 500, gas: false }],
        })
        .mockResolvedValueOnce({
          ok: true,
          json: async () => ({
            mined: { nodeId: 'belt-core-01', oreItemId: 'ore-iron-crystal', quantity: 40, commandId: 'c1' },
            refined: [{ itemId: 'mat-alloy-t1', quantity: 20 }],
            job: { jobId: 'job-1', ownerId: 'local-pilot', outputItemId: 'mod-beam-t1', outputQuantity: 1, status: 'CLAIMED' },
            hangarBeam: 1,
            outboxEvents: 3,
          }),
        })
        .mockResolvedValueOnce({
          ok: true,
          json: async () => [{ nodeId: 'belt-core-01', oreItemId: 'ore-iron-crystal', remaining: 460, richness: 500, gas: false }],
        }),
    )

    const store = useIndustryStore()
    await store.loadCatalog()
    expect(store.blueprints[0]?.blueprintTypeId).toBe('bp-mod-beam-t1')

    await store.runDemoPipeline()
    expect(store.lastPipeline?.hangarBeam).toBe(1)
    expect(store.lastPipeline?.job.status).toBe('CLAIMED')
    expect(store.nodes[0]?.remaining).toBe(460)
  })

  it('maps pipeline failure to i18n error code', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }))
    const store = useIndustryStore()
    await expect(store.runDemoPipeline()).rejects.toThrow('industry.error.pipeline')
    expect(store.errorCode).toBe('industry.error.pipeline')
  })
})
