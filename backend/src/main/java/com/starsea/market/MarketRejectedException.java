package com.starsea.market;

public class MarketRejectedException extends RuntimeException {
    private final String code;

    public MarketRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
