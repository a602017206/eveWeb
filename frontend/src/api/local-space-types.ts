export type CelestialKind = 'PLANET' | 'BELT' | 'STATION' | 'STRUCTURE' | 'GATE'

export type PilotLocalStatus = 'IN_SPACE' | 'WARPING' | 'DOCKED'

export type Celestial = {
  celestialId: string
  systemId: string
  kind: CelestialKind
  nameKey: string
  x: number
  y: number
  structureId: string | null
  resourceNodeId: string | null
  targetSystemId: string | null
  linkId: string | null
  services: string[]
}

export type PilotLocalState = {
  pilotId: string
  systemId: string
  status: PilotLocalStatus
  x: number
  y: number
  nearCelestialId: string | null
  dockedStructureId: string | null
  activeShipId: string
}

export type HoldCapacity = {
  hullId: string
  volumeUsed: number
  volumeLimit: number
  massUsed: number
  massLimit: number
}
