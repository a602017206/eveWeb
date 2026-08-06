package com.starsea.navigation;

public class TransitRejectedException extends RuntimeException {
    private final String code;

    public TransitRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
