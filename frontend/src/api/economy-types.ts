export interface EconomyDemoResult {
  sellOrderId: string
  fills: number
  contractStatus: string
  sellerWallet: number
  buyerHangarAlloy: number
  sellerHangarAlloy: number
}

export interface StructureDemoResult {
  structureId: string
  status: string
  systemId: string
  services: string[]
}

export interface StructureDefinition {
  structureClass: string
  serviceSlots: number
  storageVolume: number
  p0Services: string[]
}
