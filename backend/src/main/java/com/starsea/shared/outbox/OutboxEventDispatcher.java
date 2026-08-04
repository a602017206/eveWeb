package com.starsea.shared.outbox;

import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/**
 * 可靠 Outbox 轮询器。
 *
 * <p>只有广播调用正常返回的事件才会写入 published_at。发布失败时抛出异常使事务回滚，
 * 下一轮轮询可再次投递；客户端必须按 eventId 去重。</p>
 */
class OutboxEventDispatcher {
    private static final int BATCH_SIZE = 100;

    private final OutboxEventRepository repository;
    private final DomainEventBroadcaster broadcaster;

    OutboxEventDispatcher(OutboxEventRepository repository, DomainEventBroadcaster broadcaster) {
        this.repository = repository;
        this.broadcaster = broadcaster;
    }

    @Scheduled(fixedDelayString = "${starsea.outbox.poll-delay-ms:1000}")
    @Transactional
    public void dispatchPendingEvents() {
        for (var event : repository.findUnpublished(BATCH_SIZE)) {
            broadcaster.broadcast(event);
            repository.markPublished(event.eventId(), Instant.now());
        }
    }
}
