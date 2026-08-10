import type { Celestial, PilotLocalState } from './local-space-types'

export async function fetchCelestials(
  systemId: string,
  fetcher: typeof fetch = fetch,
): Promise<Celestial[]> {
  const response = await fetcher(`/api/v1/local-space/systems/${encodeURIComponent(systemId)}/celestials`)
  if (!response.ok) {
    throw new Error(`celestials_failed:${response.status}`)
  }
  return (await response.json()) as Celestial[]
}

export async function fetchLocalState(
  pilotId: string,
  systemId?: string,
  fetcher: typeof fetch = fetch,
): Promise<PilotLocalState> {
  const query = systemId ? `?systemId=${encodeURIComponent(systemId)}` : ''
  const response = await fetcher(`/api/v1/local-space/pilots/${encodeURIComponent(pilotId)}/state${query}`)
  if (!response.ok) {
    throw new Error(`local_state_failed:${response.status}`)
  }
  return (await response.json()) as PilotLocalState
}

export async function warpLocal(
  pilotId: string,
  celestialId: string,
  fetcher: typeof fetch = fetch,
): Promise<PilotLocalState> {
  const response = await fetcher(`/api/v1/local-space/pilots/${encodeURIComponent(pilotId)}/warp`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ celestialId }),
  })
  if (!response.ok) {
    throw new Error(`warp_failed:${response.status}`)
  }
  return (await response.json()) as PilotLocalState
}

export async function dockLocal(
  pilotId: string,
  celestialId: string,
  fetcher: typeof fetch = fetch,
): Promise<PilotLocalState> {
  const response = await fetcher(`/api/v1/local-space/pilots/${encodeURIComponent(pilotId)}/dock`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ celestialId }),
  })
  if (!response.ok) {
    throw new Error(`dock_failed:${response.status}`)
  }
  return (await response.json()) as PilotLocalState
}

export async function undockLocal(pilotId: string, fetcher: typeof fetch = fetch): Promise<PilotLocalState> {
  const response = await fetcher(`/api/v1/local-space/pilots/${encodeURIComponent(pilotId)}/undock`, {
    method: 'POST',
  })
  if (!response.ok) {
    throw new Error(`undock_failed:${response.status}`)
  }
  return (await response.json()) as PilotLocalState
}
