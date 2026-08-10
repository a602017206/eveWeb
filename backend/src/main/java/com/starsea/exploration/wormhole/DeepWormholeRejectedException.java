package com.starsea.exploration.wormhole;

public class DeepWormholeRejectedException extends RuntimeException {
    private final String code;

    public DeepWormholeRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
