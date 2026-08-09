import type { RiftDemo } from './wormhole-types'

export type { RiftDemo } from './wormhole-types'

type FetchLike = typeof fetch

export async function runRiftDemo(
  payload: { pilotId?: string; commandId?: string } = {},
  fetcher: FetchLike = fetch,
): Promise<RiftDemo> {
  const response = await fetcher('/api/v1/wormholes/demo/rift', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`rift demo failed: ${response.status}`)
  }
  return (await response.json()) as RiftDemo
}
