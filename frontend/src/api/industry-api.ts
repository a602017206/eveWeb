import type {
  BlueprintDefinition,
  IndustryPipelineResult,
  ResourceNode,
} from './industry-types'

export type { BlueprintDefinition, IndustryPipelineResult, ResourceNode } from './industry-types'

type FetchLike = typeof fetch

export async function fetchBlueprintCatalog(fetcher: FetchLike = fetch): Promise<BlueprintDefinition[]> {
  const response = await fetcher('/api/v1/industry/blueprints')
  if (!response.ok) {
    throw new Error(`blueprint catalog failed: ${response.status}`)
  }
  return (await response.json()) as BlueprintDefinition[]
}

export async function fetchResourceNodes(fetcher: FetchLike = fetch): Promise<ResourceNode[]> {
  const response = await fetcher('/api/v1/industry/nodes')
  if (!response.ok) {
    throw new Error(`resource nodes failed: ${response.status}`)
  }
  return (await response.json()) as ResourceNode[]
}

export async function runIndustryDemoPipeline(
  payload: { ownerId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<IndustryPipelineResult> {
  const response = await fetcher('/api/v1/industry/demo/pipeline', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`industry pipeline failed: ${response.status}`)
  }
  return (await response.json()) as IndustryPipelineResult
}

export type MiningCycleResult = {
  nodeId: string
  oreItemId: string
  quantity: number
  commandId: string
}

export async function runMiningCycle(
  input: {
    ownerId: string
    nodeId: string
    containerId: string
    cycles?: number
    commandId?: string
  },
  fetcher: FetchLike = fetch,
): Promise<MiningCycleResult> {
  const response = await fetcher('/api/v1/industry/mining/cycle', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      ownerId: input.ownerId,
      nodeId: input.nodeId,
      containerId: input.containerId,
      cycles: input.cycles ?? 1,
      commandId: input.commandId ?? `mine-${Date.now()}`,
    }),
  })
  if (!response.ok) {
    throw new Error(`mining_failed:${response.status}`)
  }
  return (await response.json()) as MiningCycleResult
}
