package com.starsea.universe;

public class UnknownSystemException extends RuntimeException {
    UnknownSystemException(String systemId) {
        super("Unknown system: " + systemId);
    }
}
