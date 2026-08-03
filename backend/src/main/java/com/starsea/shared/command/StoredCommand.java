package com.starsea.shared.command;

record StoredCommand(String payloadFingerprint, CommandReceipt receipt) {
}
