import type { P2Demo } from './p2-types'

export type { P2Demo } from './p2-types'

type FetchLike = typeof fetch

export async function runP2Demo(
  payload: { pilotId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<P2Demo> {
  const response = await fetcher('/api/v1/p2/demo/escalation', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`p2 demo failed: ${response.status}`)
  }
  return (await response.json()) as P2Demo
}
