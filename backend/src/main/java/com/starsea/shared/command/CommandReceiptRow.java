package com.starsea.shared.command;

import java.time.Instant;
import java.util.UUID;

/** 命令回执表行；只保存稳定 ID、规则版本和机器可读状态码。 */
record CommandReceiptRow(String playerId, String commandId, String payloadFingerprint, long expectedVersion,
                         long resultingVersion, String ruleVersion, String status, Instant acceptedAt) {

    static CommandReceiptRow from(String playerId, String payloadFingerprint, long expectedVersion,
                                  CommandReceipt receipt, String ruleVersion) {
        return new CommandReceiptRow(playerId, receipt.commandId().toString(), payloadFingerprint, expectedVersion,
                receipt.resultingVersion(), ruleVersion, receipt.status(), receipt.acceptedAt());
    }

    CommandReceipt toReceipt() {
        return new CommandReceipt(UUID.fromString(commandId), resultingVersion, status, acceptedAt);
    }
}
