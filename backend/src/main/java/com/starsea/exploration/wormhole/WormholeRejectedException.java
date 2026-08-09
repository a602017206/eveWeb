package com.starsea.exploration.wormhole;

public class WormholeRejectedException extends RuntimeException {
    private final String code;

    public WormholeRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
