package com.starsea.industry;

public class IndustryRejectedException extends RuntimeException {
    private final String code;

    public IndustryRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
