/** HUD 视口面积占比预算：侧栏+顶栏合计不得超过 25%。 */
export function hudViewportRatio(hudAreaPx: number, viewportAreaPx: number): number {
  if (viewportAreaPx <= 0) {
    throw new Error('INVALID_VIEWPORT')
  }
  if (hudAreaPx < 0) {
    throw new Error('INVALID_HUD')
  }
  return hudAreaPx / viewportAreaPx
}

export function assertHudBudget(ratio: number, max = 0.25): boolean {
  return ratio <= max
}
