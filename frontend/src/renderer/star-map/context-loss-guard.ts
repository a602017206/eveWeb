/** WebGL context loss 防护：丢失时标记，恢复后允许重建 renderer。 */
export type ContextLossState = {
  lost: boolean
  recoveries: number
}

export function createContextLossGuard(): {
  state: ContextLossState
  onLost: () => void
  onRestored: () => boolean
} {
  const state: ContextLossState = { lost: false, recoveries: 0 }
  return {
    state,
    onLost: () => {
      state.lost = true
    },
    onRestored: () => {
      if (!state.lost) {
        return false
      }
      state.lost = false
      state.recoveries += 1
      return true
    },
  }
}
