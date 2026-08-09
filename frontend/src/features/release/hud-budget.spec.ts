import { describe, expect, it } from 'vitest'

import { assertHudBudget, hudViewportRatio } from './hud-budget'

describe('hud budget', () => {
  it('accepts hud under 25 percent', () => {
    const ratio = hudViewportRatio(200 * 900, 1440 * 900)
    expect(ratio).toBeLessThanOrEqual(0.25)
    expect(assertHudBudget(ratio)).toBe(true)
  })

  it('rejects oversized hud overlays', () => {
    const ratio = hudViewportRatio(800 * 900, 1440 * 900)
    expect(assertHudBudget(ratio)).toBe(false)
  })
})
