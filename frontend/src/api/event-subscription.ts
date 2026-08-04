/**
 * 服务端 Outbox 事件在客户端的只读传输结构。
 * 客户端不得根据此接口自行计算货币、伤害、库存或其他领域结果。
 */
export interface DomainEvent {
  eventId: string
  commandId: string
  aggregateId: string
  eventType: string
  ruleVersion: string
  payload: Record<string, unknown>
  occurredAt: string
}

/** 便于测试替换浏览器 WebSocket 的最小接口。 */
interface EventSocket {
  onmessage: ((event: MessageEvent<string>) => void) | null
  close(): void
}

/**
 * 订阅服务端推送事件。
 *
 * 该函数只解析并转发事件；由调用方决定如何刷新只读 UI，不能在这里写入游戏结算状态。
 */
export function subscribeDomainEvents(
  url: string,
  onEvent: (event: DomainEvent) => void,
  createSocket: (url: string) => EventSocket = (socketUrl) => new WebSocket(socketUrl),
) {
  // 工厂注入使单元测试不依赖浏览器网络，也避免在此层引入游戏逻辑。
  const socket = createSocket(url)
  // 服务端 schema 是权威契约；运行时进一步校验会在契约校验层补充。
  socket.onmessage = (message) => onEvent(JSON.parse(message.data) as DomainEvent)

  // 明确返回关闭句柄，路由切换或组件卸载时必须释放连接。
  return { close: () => socket.close() }
}
