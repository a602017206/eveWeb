package com.starsea.exploration.wormhole;

public class PirateRejectedException extends RuntimeException {
    private final String code;

    public PirateRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
