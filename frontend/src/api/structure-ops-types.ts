export interface StructureOpsDemo {
  structureId: string
  hullStatus: string
  shipyardStatus: string
  fuel: number
  services: Array<{ serviceType: string; status: string }>
}
