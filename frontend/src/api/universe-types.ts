export type LinkVisibility = 'PUBLIC' | 'HIDDEN'

export interface SystemNode {
  systemId: string
  nameKey: string
  security: number
  regionTier: string
  x: number
  y: number
  z: number
  marketType: string
  buildingPermit: boolean
  sovereigntyEligible: boolean
  tags: string[]
}

export interface TransitLink {
  linkId: string
  fromSystemId: string
  toSystemId: string
  linkType: string
  visibility: LinkVisibility
  shipClassCap: string
  singleMassCap: number
  remainingMass: number
  stability: number
}

export interface SectorView {
  centerSystemId: string
  hops: number
  systems: SystemNode[]
  links: TransitLink[]
}
