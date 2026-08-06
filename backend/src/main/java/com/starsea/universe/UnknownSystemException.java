package com.starsea.universe;

class UnknownSystemException extends RuntimeException {
    UnknownSystemException(String systemId) {
        super("Unknown system: " + systemId);
    }
}
