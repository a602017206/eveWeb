package com.starsea.shared.outbox;

/** 已连接游戏客户端的传输端口；领域发布器不依赖具体 WebSocket 实现。 */
interface GameEventMessageSink {
    void broadcast(String message);
}
