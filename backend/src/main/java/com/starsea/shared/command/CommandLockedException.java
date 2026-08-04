package com.starsea.shared.command;

/** 同一玩家已有命令在结算中，调用方应在短暂退避后读取快照并重试。 */
public class CommandLockedException extends RuntimeException {
    public CommandLockedException() {
        super("another command for this player is currently being processed");
    }
}
