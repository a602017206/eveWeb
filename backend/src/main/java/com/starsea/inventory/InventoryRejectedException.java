package com.starsea.inventory;

public class InventoryRejectedException extends RuntimeException {
    private final String code;

    public InventoryRejectedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
