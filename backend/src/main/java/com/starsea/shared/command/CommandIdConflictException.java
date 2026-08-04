package com.starsea.shared.command;

/**
 * 同一玩家重复使用 commandId、但改变了命令内容时抛出。
 */
public class CommandIdConflictException extends RuntimeException {
    public CommandIdConflictException() {
        super("commandId was already used with a different payload");
    }
}
