package com.starsea.shared.command;

/** 与 command_aggregate_version 表对应的最小持久化行。 */
record CommandAggregateVersionRow(String playerId, long version) {
}
