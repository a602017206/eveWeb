package com.starsea.structure.service;

public class ServiceRejectedException extends RuntimeException {
    private final String code;

    public ServiceRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
