package com.starsea.industry.t3;

public class T3RejectedException extends RuntimeException {
    private final String code;

    public T3RejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
