package com.starsea.structure.hull;

public class StructureRejectedException extends RuntimeException {
    private final String code;

    public StructureRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
