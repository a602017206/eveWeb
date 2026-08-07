package com.starsea.ship;

public class FittingRejectedException extends RuntimeException {
    private final String code;

    public FittingRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
