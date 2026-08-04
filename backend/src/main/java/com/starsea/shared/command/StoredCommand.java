package com.starsea.shared.command;

/** 内部已接收命令记录，用于快速判断重放还是 commandId 冲突。 */
record StoredCommand(String payloadFingerprint, CommandReceipt receipt) {
}
