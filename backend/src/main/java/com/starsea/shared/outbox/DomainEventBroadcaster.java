package com.starsea.shared.outbox;

/** 将已经提交到数据库的事件推送给连接中的只读客户端。 */
interface DomainEventBroadcaster {
    void broadcast(OutboxEvent event);
}
