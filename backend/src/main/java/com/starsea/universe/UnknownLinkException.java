package com.starsea.universe;

public class UnknownLinkException extends RuntimeException {
    public UnknownLinkException(String linkId) {
        super("Unknown link: " + linkId);
    }
}
