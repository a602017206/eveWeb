import type { ReleaseDemo } from './release-types'

export type { ReleaseDemo } from './release-types'

type FetchLike = typeof fetch

export async function runReleaseDemo(
  payload: Record<string, unknown> = {},
  fetcher: FetchLike = fetch,
): Promise<ReleaseDemo> {
  const response = await fetcher('/api/v1/release/demo/gates', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  if (!response.ok) {
    throw new Error(`release demo failed: ${response.status}`)
  }
  return (await response.json()) as ReleaseDemo
}
