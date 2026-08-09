package com.starsea.ai;

public class AiRejectedException extends RuntimeException {
    private final String code;

    public AiRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
