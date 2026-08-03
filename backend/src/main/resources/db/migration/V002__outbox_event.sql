CREATE TABLE outbox_event (
    event_id CHAR(36) NOT NULL PRIMARY KEY,
    command_id CHAR(36) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(128) NOT NULL,
    rule_version VARCHAR(64) NOT NULL,
    payload JSON NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6) NULL
);
