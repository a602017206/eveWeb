import type { SectorView } from './universe-types'

export async function fetchSector(
  center: string,
  hops = 2,
  discovered: string[] = [],
  fetcher: typeof fetch = fetch,
): Promise<SectorView> {
  const params = new URLSearchParams({
    center,
    hops: String(hops),
  })
  if (discovered.length > 0) {
    params.set('discovered', discovered.join(','))
  }
  const response = await fetcher(`/api/v1/universe/sectors?${params.toString()}`)
  if (!response.ok) {
    throw new Error(`sector_fetch_failed:${response.status}`)
  }
  return (await response.json()) as SectorView
}

export async function fetchAllSystems(fetcher: typeof fetch = fetch): Promise<SectorView> {
  const response = await fetcher('/api/v1/universe/systems')
  if (!response.ok) {
    throw new Error(`systems_fetch_failed:${response.status}`)
  }
  return (await response.json()) as SectorView
}
