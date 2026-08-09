import { describe, expect, it } from 'vitest'

import { createContextLossGuard } from './context-loss-guard'

describe('webgl context loss guard', () => {
  it('tracks loss and recovery without inventing game state', () => {
    const guard = createContextLossGuard()
    expect(guard.state.lost).toBe(false)
    guard.onLost()
    expect(guard.state.lost).toBe(true)
    expect(guard.onRestored()).toBe(true)
    expect(guard.state.lost).toBe(false)
    expect(guard.state.recoveries).toBe(1)
    expect(guard.onRestored()).toBe(false)
  })
})
