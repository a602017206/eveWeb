package com.starsea.shared.command;

public class CommandIdConflictException extends RuntimeException {
    public CommandIdConflictException() {
        super("commandId was already used with a different payload");
    }
}
