package com.starsea.structure.service;

public enum ServiceRuntimeStatus {
    INSTALLING,
    BOOTING,
    ACTIVE,
    PAUSED,
    PAUSED_DEPENDENCY,
    PAUSED_FUEL,
    PAUSED_REINFORCEMENT,
    DAMAGED,
    DESTROYED
}
