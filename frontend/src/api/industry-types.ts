export interface BlueprintDefinition {
  blueprintTypeId: string
  outputItemId: string
  outputQuantity: number
  maxMaterialEfficiency: number
  maxTimeEfficiency: number
  requiredFacility: string
  baseSeconds: number
}

export interface ResourceNode {
  nodeId: string
  oreItemId: string
  richness: number
  remaining: number
  gas: boolean
}

export interface ManufacturingJob {
  jobId: string
  ownerId: string
  outputItemId: string
  outputQuantity: number
  status: string
}

export interface MiningCycleResult {
  nodeId: string
  oreItemId: string
  quantity: number
  commandId: string
}

export interface IndustryPipelineResult {
  mined: MiningCycleResult
  refined: Array<{ itemId: string; quantity: number }>
  job: ManufacturingJob
  hangarBeam: number
  outboxEvents: number
}
