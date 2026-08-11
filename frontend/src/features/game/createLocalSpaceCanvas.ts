import type { Celestial, PilotLocalState } from '../../api/local-space-types'

const KIND_COLOR: Record<string, string> = {
  PLANET: '#6eb8ff',
  BELT: '#c8a45a',
  STATION: '#3db8a0',
  STRUCTURE: '#7f92a6',
  GATE: '#c8922a',
}

export type LocalSpaceCanvasApi = {
  resize: (width: number, height: number) => void
  setScene: (
    celestials: Celestial[],
    state: PilotLocalState | null,
    selectedId: string | null,
    labelById: Record<string, string>,
  ) => void
  dispose: () => void
}

export function createLocalSpaceCanvas(
  canvas: HTMLCanvasElement,
  onSelect: (celestialId: string) => void,
  onContext?: (celestialId: string, clientX: number, clientY: number) => void,
): LocalSpaceCanvasApi {
  const maybeCtx = canvas.getContext('2d')
  if (!maybeCtx) {
    throw new Error('2d_unavailable')
  }
  const ctx: CanvasRenderingContext2D = maybeCtx

  let width = canvas.clientWidth || 640
  let height = canvas.clientHeight || 480
  let celestials: Celestial[] = []
  let state: PilotLocalState | null = null
  let selectedId: string | null = null
  let labels: Record<string, string> = {}
  let disposed = false

  const world = { minX: -180, maxX: 180, minY: -160, maxY: 160 }

  function toScreen(x: number, y: number): { sx: number; sy: number } {
    const pad = 48
    const sx = pad + ((x - world.minX) / (world.maxX - world.minX)) * (width - pad * 2)
    const sy = pad + ((y - world.minY) / (world.maxY - world.minY)) * (height - pad * 2)
    return { sx, sy }
  }

  function draw(): void {
    if (disposed) {
      return
    }
    ctx.clearRect(0, 0, width, height)
    const gradient = ctx.createRadialGradient(width * 0.5, height * 0.45, 20, width * 0.5, height * 0.5, width * 0.7)
    gradient.addColorStop(0, 'rgba(9, 22, 34, 0.16)')
    gradient.addColorStop(1, 'rgba(3, 8, 17, 0.42)')
    ctx.fillStyle = gradient
    ctx.fillRect(0, 0, width, height)

    // 稳定的背景星尘：即使本域数据尚在同步，舰桥仍有可读的空间深度。
    for (let index = 0; index < 72; index += 1) {
      const sx = ((index * 83) % Math.max(1, Math.floor(width))) + 0.5
      const sy = ((index * 137) % Math.max(1, Math.floor(height))) + 0.5
      const size = index % 11 === 0 ? 1.5 : 0.65
      ctx.beginPath()
      ctx.arc(sx, sy, size, 0, Math.PI * 2)
      ctx.fillStyle = index % 9 === 0 ? 'rgba(105, 194, 208, 0.75)' : 'rgba(215, 226, 236, 0.42)'
      ctx.fill()
    }

    for (const celestial of celestials) {
      const { sx, sy } = toScreen(celestial.x, celestial.y)
      const selected = celestial.celestialId === selectedId
      const radius = celestial.kind === 'PLANET' ? 14 : celestial.kind === 'STATION' ? 11 : 8
      ctx.beginPath()
      ctx.arc(sx, sy, radius, 0, Math.PI * 2)
      ctx.fillStyle = KIND_COLOR[celestial.kind] ?? '#d7e2ec'
      ctx.fill()
      if (selected) {
        ctx.strokeStyle = '#d7e2ec'
        ctx.lineWidth = 2
        ctx.stroke()
      }
      ctx.fillStyle = 'rgba(215,226,236,0.9)'
      ctx.font = '12px "Noto Sans SC", sans-serif'
      const label = labels[celestial.celestialId] ?? celestial.nameKey
      ctx.fillText(label, sx + radius + 6, sy + 4)
    }

    if (state) {
      const { sx, sy } = toScreen(state.x, state.y)
      ctx.beginPath()
      ctx.moveTo(sx, sy - 10)
      ctx.lineTo(sx + 8, sy + 8)
      ctx.lineTo(sx - 8, sy + 8)
      ctx.closePath()
      ctx.fillStyle = '#f0d78c'
      ctx.fill()
      ctx.fillStyle = '#f0d78c'
      ctx.font = '11px "Noto Sans SC", sans-serif'
      ctx.fillText('YOU', sx - 10, sy - 14)
    }
  }

  function hitTest(clientX: number, clientY: number): string | null {
    const rect = canvas.getBoundingClientRect()
    const x = clientX - rect.left
    const y = clientY - rect.top
    let best: { id: string; dist: number } | null = null
    for (const celestial of celestials) {
      const { sx, sy } = toScreen(celestial.x, celestial.y)
      const dist = Math.hypot(sx - x, sy - y)
      if (dist <= 22 && (!best || dist < best.dist)) {
        best = { id: celestial.celestialId, dist }
      }
    }
    return best?.id ?? null
  }

  function onClick(event: MouseEvent): void {
    const id = hitTest(event.clientX, event.clientY)
    if (id) {
      onSelect(id)
    }
  }

  function onContextMenu(event: MouseEvent): void {
    event.preventDefault()
    const id = hitTest(event.clientX, event.clientY)
    if (id && onContext) {
      onSelect(id)
      onContext(id, event.clientX, event.clientY)
    }
  }

  canvas.addEventListener('click', onClick)
  canvas.addEventListener('contextmenu', onContextMenu)

  function resize(nextWidth: number, nextHeight: number): void {
    width = Math.max(1, nextWidth)
    height = Math.max(1, nextHeight)
    const dpr = window.devicePixelRatio || 1
    canvas.width = Math.floor(width * dpr)
    canvas.height = Math.floor(height * dpr)
    canvas.style.width = `${width}px`
    canvas.style.height = `${height}px`
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
    draw()
  }

  return {
    resize,
    setScene(nextCelestials, nextState, nextSelected, nextLabels) {
      celestials = nextCelestials
      state = nextState
      selectedId = nextSelected
      labels = nextLabels
      draw()
    },
    dispose() {
      disposed = true
      canvas.removeEventListener('click', onClick)
      canvas.removeEventListener('contextmenu', onContextMenu)
    },
  }
}
