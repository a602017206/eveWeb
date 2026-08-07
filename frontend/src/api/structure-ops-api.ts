import type { StructureOpsDemo } from './structure-ops-types'

export type { StructureOpsDemo } from './structure-ops-types'

type FetchLike = typeof fetch

export async function runStructureOpsDemo(
  payload: { ownerId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<StructureOpsDemo> {
  const response = await fetcher('/api/v1/structures/demo/ops', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`structure ops demo failed: ${response.status}`)
  }
  return (await response.json()) as StructureOpsDemo
}
