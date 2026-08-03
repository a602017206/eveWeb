CREATE TABLE command_aggregate_version (
    player_id VARCHAR(64) NOT NULL PRIMARY KEY,
    version BIGINT NOT NULL
);

CREATE TABLE command_receipt (
    player_id VARCHAR(64) NOT NULL,
    command_id CHAR(36) NOT NULL,
    payload_fingerprint CHAR(64) NOT NULL,
    expected_version BIGINT NOT NULL,
    resulting_version BIGINT NOT NULL,
    rule_version VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    accepted_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (player_id, command_id)
);

CREATE TABLE outbox_event (
    event_id CHAR(36) NOT NULL PRIMARY KEY,
    command_id CHAR(36) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(128) NOT NULL,
    rule_version VARCHAR(64) NOT NULL,
    payload JSON NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6) NULL,
    INDEX idx_outbox_event_unpublished (published_at, occurred_at)
);
