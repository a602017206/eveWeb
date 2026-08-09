package com.starsea.sovereignty;

public class SovereigntyRejectedException extends RuntimeException {
    private final String code;

    public SovereigntyRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
