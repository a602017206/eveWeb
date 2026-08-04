CREATE TABLE config_version (
    version_code VARCHAR(64) NOT NULL PRIMARY KEY,
    schema_code VARCHAR(128) NOT NULL,
    definition JSON NOT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL
);

CREATE TABLE config_version_reference (
    reference_id CHAR(36) NOT NULL PRIMARY KEY,
    version_code VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    actor_id VARCHAR(64) NOT NULL,
    command_id CHAR(36) NOT NULL,
    rule_version VARCHAR(64) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_config_version_reference_version
        FOREIGN KEY (version_code) REFERENCES config_version(version_code),
    INDEX idx_config_version_reference_aggregate (aggregate_type, aggregate_id)
);
