package com.starsea.shared.outbox;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** 注册同源的游戏事件 WebSocket；跨域策略由反向代理或后续认证层显式配置。 */
@Configuration
@EnableWebSocket
class GameWebSocketConfiguration implements WebSocketConfigurer {
    private final GameEventWebSocketHandler handler;

    GameWebSocketConfiguration(GameEventWebSocketHandler handler) {
        this.handler = handler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/game");
    }
}
