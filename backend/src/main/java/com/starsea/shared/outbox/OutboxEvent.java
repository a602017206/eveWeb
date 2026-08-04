package com.starsea.shared.outbox;

import java.time.Instant;
import java.util.UUID;

/**
 * 待可靠投递的领域事件。
 *
 * <p>事件与命令回执必须原子写入；发布器仅负责把已持久化事件传播给 WebSocket/消息通道。</p>
 */
public record OutboxEvent(UUID eventId, UUID commandId, String aggregateId, String eventType,
                          String ruleVersion, String payload, Instant occurredAt) {
}
