package com.starsea.shared.command;

import java.time.Instant;
import java.util.UUID;

public record CommandReceipt(UUID commandId, long resultingVersion, String status, Instant acceptedAt) {
}
