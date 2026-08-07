import { beforeEach, describe, expect, it, vi } from 'vitest'

import {
  probeAsset,
  shipPortraitPath,
  skyTexturePath,
  starSecuritySpritePath,
  structurePortraitPath,
} from './art-manifest'

describe('art-manifest', () => {
  beforeEach(() => {
    vi.restoreAllMocks()
  })

  it('maps stable ids to planned texture paths', () => {
    expect(skyTexturePath('core')).toContain('sky-region-core.webp')
    expect(starSecuritySpritePath(0.9)).toContain('star-sec-high.png')
    expect(shipPortraitPath('frigate', 'yaohuan')).toContain('ship-frigate-yaohuan-portrait.webp')
    expect(structurePortraitPath('SOVEREIGNTY_CORE')).toContain('structure-sovereignty-core-portrait.webp')
  })

  it('probeAsset returns false when file missing', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false }))
    await expect(probeAsset('/missing.webp')).resolves.toBe(false)
  })
})
