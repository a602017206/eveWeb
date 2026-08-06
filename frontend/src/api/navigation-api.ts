import type { ShipClass } from './navigation-types'

export type { ShipClass } from './navigation-types'
export type RouteProfile = 'FASTEST' | 'FUEL_SAVING' | 'SAFE'
export type MassBand = 'STABLE' | 'DEGRADED' | 'CRITICAL' | 'COLLAPSING'

export interface RoutePlan {
  fromSystemId: string
  toSystemId: string
  profile: RouteProfile
  linkIds: string[]
  systemIds: string[]
  hops: number
  fuelCost: number
  averageSecurity: number
}

export interface TransitResult {
  pilotId: string
  linkId: string
  fromSystemId: string
  toSystemId: string
  consumedMass: number
  remainingMass: number
  massBand: MassBand
  remainingFuel: number
}

export interface MassStatus {
  linkId: string
  remainingMass: number
  capacity: number
  ratio: number
  band: MassBand
}

export async function planRoute(
  from: string,
  to: string,
  profile: RouteProfile = 'FASTEST',
  fetcher: typeof fetch = fetch,
): Promise<RoutePlan> {
  const params = new URLSearchParams({ from, to, profile })
  const response = await fetcher(`/api/v1/navigation/routes?${params}`)
  if (!response.ok) {
    throw new Error(`route_failed:${response.status}`)
  }
  return (await response.json()) as RoutePlan
}

export async function fetchMassStatus(linkId: string, fetcher: typeof fetch = fetch): Promise<MassStatus> {
  const response = await fetcher(`/api/v1/navigation/links/${encodeURIComponent(linkId)}/mass`)
  if (!response.ok) {
    throw new Error(`mass_failed:${response.status}`)
  }
  return (await response.json()) as MassStatus
}

export async function ensurePilotLocation(
  pilotId: string,
  systemId: string,
  fetcher: typeof fetch = fetch,
): Promise<void> {
  const response = await fetcher(`/api/v1/navigation/pilots/${encodeURIComponent(pilotId)}/location`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ systemId }),
  })
  if (!response.ok) {
    throw new Error(`location_failed:${response.status}`)
  }
}

export async function requestTransit(
  input: {
    pilotId: string
    linkId: string
    shipClass: ShipClass
    mass: number
    fuelUnits: number
  },
  fetcher: typeof fetch = fetch,
): Promise<TransitResult> {
  const response = await fetcher('/api/v1/navigation/transit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
  if (!response.ok) {
    throw new Error(`transit_failed:${response.status}`)
  }
  return (await response.json()) as TransitResult
}
