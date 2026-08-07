package com.starsea.structure.reinforcement;

public class ReinforcementRejectedException extends RuntimeException {
    private final String code;

    public ReinforcementRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
