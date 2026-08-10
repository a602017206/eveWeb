package com.starsea.localspace;

public final class LocalSpaceRejectedException extends RuntimeException {
    private final String code;

    public LocalSpaceRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
