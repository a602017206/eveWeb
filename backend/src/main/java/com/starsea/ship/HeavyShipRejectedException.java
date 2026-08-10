package com.starsea.ship;

public class HeavyShipRejectedException extends RuntimeException {
    private final String code;

    public HeavyShipRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
