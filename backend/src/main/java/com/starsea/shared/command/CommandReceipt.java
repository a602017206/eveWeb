package com.starsea.shared.command;

import java.time.Instant;
import java.util.UUID;

/**
 * 服务端接受命令后的不可变回执；重放同一命令必须返回同一份回执。
 */
public record CommandReceipt(UUID commandId, long resultingVersion, String status, Instant acceptedAt) {
}
