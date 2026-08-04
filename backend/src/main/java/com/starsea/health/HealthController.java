package com.starsea.health;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 无状态健康检查接口。
 *
 * <p>该接口只表明 HTTP 应用可用，不表示 MySQL、Redis 或 Outbox 投递器已经就绪。</p>
 */
@RestController
@RequestMapping("/api/v1/health")
class HealthController {
    @GetMapping
    Map<String, String> health() {
        // 使用固定且机器可读的状态码，便于容器编排和监控系统探测。
        return Map.of("status", "UP");
    }
}
