import type { SovereigntyDemo } from './sovereignty-types'

export type { SovereigntyDemo } from './sovereignty-types'

type FetchLike = typeof fetch

export async function runSovereigntyDemo(
  payload: { fleetId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<SovereigntyDemo> {
  const response = await fetcher('/api/v1/sovereignty/demo/claim', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`sovereignty demo failed: ${response.status}`)
  }
  return (await response.json()) as SovereigntyDemo
}
