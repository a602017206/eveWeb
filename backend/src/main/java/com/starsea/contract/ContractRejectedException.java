package com.starsea.contract;

public class ContractRejectedException extends RuntimeException {
    private final String code;

    public ContractRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
