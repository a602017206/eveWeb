package com.starsea.shared.command;

import java.util.UUID;

/**
 * 进入领域层的标准化玩家意图。
 *
 * @param playerId 归属玩家/聚合所有者
 * @param commandId 客户端生成的幂等键
 * @param expectedVersion 客户端读取快照时看到的聚合版本
 * @param ruleVersion 本次结算必须使用的规则版本
 * @param commandType 由受控路由定义的命令类型
 * @param payload 未结算的意图参数 JSON
 */
public record CommandEnvelope(
        String playerId,
        UUID commandId,
        long expectedVersion,
        String ruleVersion,
        String commandType,
        String payload) {
}
