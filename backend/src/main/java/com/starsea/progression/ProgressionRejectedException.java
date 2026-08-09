package com.starsea.progression;

public class ProgressionRejectedException extends RuntimeException {
    private final String code;

    public ProgressionRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
