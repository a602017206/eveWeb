package com.starsea.release;

public class ReleaseGateRejectedException extends RuntimeException {
    private final String code;

    public ReleaseGateRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
