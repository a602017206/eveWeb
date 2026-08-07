import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'

import { useCombatStore } from './combat'

describe('combat store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.restoreAllMocks()
  })

  it('stores explainable demo timeline', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          commandId: 'cmd-1',
          attacker: {
            id: 'atk',
            capacitor: 180,
            heat: 5,
            evacuateProgress: 0,
            shieldHp: 120,
            armorHp: 100,
            structureHp: 80,
          },
          defender: {
            id: 'def',
            capacitor: 120,
            heat: 0,
            evacuateProgress: 0,
            shieldHp: 0,
            armorHp: 6,
            structureHp: 20,
          },
          log: ['[ATTACK] mod-beam-t1 THERMAL amount=40 layer=SHIELD (resisted)'],
          modulesActivated: ['mod-beam-t1'],
          loot: [],
          insurancePayout: 0,
          destroyed: false,
        }),
      }),
    )

    const store = useCombatStore()
    await store.runDemo('cmd-1')
    expect(store.lastResult?.log[0]).toContain('SHIELD')
    expect(store.lastResult?.modulesActivated).toContain('mod-beam-t1')
  })

  it('maps resolve failure to i18n error code', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 500 }))
    const store = useCombatStore()
    await expect(store.runDemo()).rejects.toThrow('combat.error.resolve')
    expect(store.errorCode).toBe('combat.error.resolve')
  })
})
