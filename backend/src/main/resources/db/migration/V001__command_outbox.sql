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
