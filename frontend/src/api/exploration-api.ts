import type { ScoutDemo } from './exploration-types'

export type { ScoutDemo } from './exploration-types'

type FetchLike = typeof fetch

export async function runScoutDemo(
  payload: { pilotId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<ScoutDemo> {
  const response = await fetcher('/api/v1/exploration/demo/scout', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`scout demo failed: ${response.status}`)
  }
  return (await response.json()) as ScoutDemo
}
