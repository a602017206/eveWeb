import { describe, expect, it } from 'vitest'

import { subscribeDomainEvents, type DomainEvent } from './event-subscription'

class FakeSocket {
  onmessage: ((event: MessageEvent<string>) => void) | null = null
  closed = false

  close() {
    this.closed = true
  }
}

describe('subscribeDomainEvents', () => {
  it('forwards received server events without applying game state', () => {
    const socket = new FakeSocket()
    const received: DomainEvent[] = []
    const subscription = subscribeDomainEvents('/ws/game', (event) => received.push(event), () => socket)

    socket.onmessage?.({ data: JSON.stringify({
      eventId: 'event-1', commandId: 'command-1', aggregateId: 'pilot-001',
      eventType: 'command.accepted', ruleVersion: 'rules-1', payload: {}, occurredAt: '2026-08-03T16:00:00Z',
    }) } as MessageEvent<string>)

    expect(received).toHaveLength(1)
    expect(socket.closed).toBe(false)
    subscription.close()
    expect(socket.closed).toBe(true)
  })
})
