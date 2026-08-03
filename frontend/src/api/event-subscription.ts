export interface DomainEvent {
  eventId: string
  commandId: string
  aggregateId: string
  eventType: string
  ruleVersion: string
  payload: Record<string, unknown>
  occurredAt: string
}

interface EventSocket {
  onmessage: ((event: MessageEvent<string>) => void) | null
  close(): void
}

export function subscribeDomainEvents(
  url: string,
  onEvent: (event: DomainEvent) => void,
  createSocket: (url: string) => EventSocket = (socketUrl) => new WebSocket(socketUrl),
) {
  const socket = createSocket(url)
  socket.onmessage = (message) => onEvent(JSON.parse(message.data) as DomainEvent)

  return { close: () => socket.close() }
}
