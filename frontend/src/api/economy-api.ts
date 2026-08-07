import type { EconomyDemoResult, StructureDefinition, StructureDemoResult } from './economy-types'

export type { EconomyDemoResult, StructureDefinition, StructureDemoResult } from './economy-types'

type FetchLike = typeof fetch

export async function runEconomyDemo(
  payload: { ownerId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<EconomyDemoResult> {
  const response = await fetcher('/api/v1/economy/demo/trade-route', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`economy demo failed: ${response.status}`)
  }
  return (await response.json()) as EconomyDemoResult
}

export async function fetchStructureCatalog(fetcher: FetchLike = fetch): Promise<StructureDefinition[]> {
  const response = await fetcher('/api/v1/structures/catalog')
  if (!response.ok) {
    throw new Error(`structure catalog failed: ${response.status}`)
  }
  return (await response.json()) as StructureDefinition[]
}

export async function runStructureDemo(
  payload: { ownerId?: string; commandId?: string; structureClass?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<StructureDemoResult> {
  const response = await fetcher('/api/v1/structures/demo/anchor', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`structure demo failed: ${response.status}`)
  }
  return (await response.json()) as StructureDemoResult
}
