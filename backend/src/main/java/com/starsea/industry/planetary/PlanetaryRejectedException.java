package com.starsea.industry.planetary;

public class PlanetaryRejectedException extends RuntimeException {
    private final String code;

    public PlanetaryRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
