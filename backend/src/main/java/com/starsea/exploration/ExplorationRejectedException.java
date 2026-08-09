package com.starsea.exploration;

public class ExplorationRejectedException extends RuntimeException {
    private final String code;

    public ExplorationRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
