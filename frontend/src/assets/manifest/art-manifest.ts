/**
 * 美术资源稳定路径（文件放入 frontend/public/assets/ 后即可被浏览器加载）。
 * 对齐 docs/ui/20260807_1115；缺失时 UI/星图回退纯色或几何体。
 */
export const ART_ROOT = {
  sky: '/assets/textures/sky',
  starMap: '/assets/textures/star-map',
  portraitsShips: '/assets/portraits/ships',
  portraitsStructures: '/assets/portraits/structures',
  markersShips: '/assets/markers/ships',
  markersStructures: '/assets/markers/structures',
  iconsHud: '/assets/icons/hud',
  iconsCiv: '/assets/icons/civ',
  iconsService: '/assets/icons/service',
  brand: '/brand',
} as const

export type SkyKey = 'void' | 'core' | 'border' | 'null' | 'rift'

export function skyTexturePath(key: SkyKey): string {
  const file = key === 'void' ? 'sky-void-base.webp' : `sky-region-${key}.webp`
  return `${ART_ROOT.sky}/${file}`
}

export function starSecuritySpritePath(security: number): string {
  if (security >= 0.8) return `${ART_ROOT.starMap}/star-sec-high.png`
  if (security >= 0.5) return `${ART_ROOT.starMap}/star-sec-mid.png`
  if (security >= 0.1) return `${ART_ROOT.starMap}/star-sec-low.png`
  return `${ART_ROOT.starMap}/star-sec-null.png`
}

export function shipPortraitPath(family: string, civ: string): string {
  return `${ART_ROOT.portraitsShips}/ship-${family}-${civ}-portrait.webp`
}

export function structurePortraitPath(structureClass: string): string {
  const key = structureClass.toLowerCase().replaceAll('_', '-')
  return `${ART_ROOT.portraitsStructures}/structure-${key}-portrait.webp`
}

export function structureMarkerPath(structureClass: string): string {
  const key = structureClass.toLowerCase().replaceAll('_', '-')
  return `${ART_ROOT.markersStructures}/structure-${key}-marker.png`
}

export async function probeAsset(url: string, fetcher: typeof fetch = fetch): Promise<boolean> {
  try {
    const response = await fetcher(url, { method: 'HEAD' })
    return response.ok
  } catch {
    return false
  }
}
