package com.starsea.shared.command;

import com.starsea.shared.config.UnknownConfigVersionException;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * 统一写命令入口。
 *
 * <p>路径中的 type 仅说明玩家意图类型；客户端提供的 payload 不包含任何可被信任的结算结果。</p>
 */
@RestController
@RequestMapping("/api/v1/commands")
class CommandController {
    private final CommandReceiptService commandReceiptService;

    CommandController(CommandReceiptService commandReceiptService) {
        this.commandReceiptService = commandReceiptService;
    }

    @PostMapping("/{type}")
    CommandReceipt receive(@PathVariable String type, @RequestBody CommandRequest request) {
        // JsonNode 保留原始结构，避免控制器解释或计算玩家提交的数值。
        return commandReceiptService.receive(new CommandEnvelope(request.playerId(), request.commandId(),
                request.expectedVersion(), request.ruleVersion(), type, request.payload().toString()));
    }

    @ExceptionHandler(CommandIdConflictException.class)
    ProblemDetail commandIdConflict(CommandIdConflictException exception) {
        // 同一幂等键对应不同意图是客户端错误，不能静默接受第二个请求。
        var problem = ProblemDetail.forStatus(409);
        problem.setType(java.net.URI.create("urn:starsea:command-id-conflict"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    @ExceptionHandler(OptimisticVersionException.class)
    ProblemDetail staleVersion(OptimisticVersionException exception) {
        // 聚合已被其他命令推进时，调用方必须读取新快照后重试。
        var problem = ProblemDetail.forStatus(409);
        problem.setType(java.net.URI.create("urn:starsea:stale-version"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    @ExceptionHandler(CommandLockedException.class)
    ProblemDetail commandInProgress(CommandLockedException exception) {
        // 告知客户端退避重试，不能绕过服务端命令串行边界。
        var problem = ProblemDetail.forStatus(409);
        problem.setType(java.net.URI.create("urn:starsea:command-in-progress"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    @ExceptionHandler(UnknownConfigVersionException.class)
    ProblemDetail inactiveRuleVersion(UnknownConfigVersionException exception) {
        // 规则版本由服务端发布；客户端引用不存在或已停用版本时无需重试，应先刷新配置清单。
        var problem = ProblemDetail.forStatus(422);
        problem.setType(java.net.URI.create("urn:starsea:inactive-rule-version"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    /**
     * HTTP 层 DTO；commandType 从路径取得，防止请求体与路由声明不一致。
     */
    record CommandRequest(String playerId, UUID commandId, long expectedVersion, String ruleVersion, JsonNode payload) {
    }
}
