import type { CombatResult } from './combat-types'

export type { CombatResult } from './combat-types'

type FetchLike = typeof fetch

export async function resolveDemoCombat(
  payload: { commandId?: string; seed?: number } = {},
  fetcher: FetchLike = fetch,
): Promise<CombatResult> {
  const response = await fetcher('/api/v1/combat/demo', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`combat demo failed: ${response.status}`)
  }
  return (await response.json()) as CombatResult
}
