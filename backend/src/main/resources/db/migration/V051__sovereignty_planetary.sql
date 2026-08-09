-- Sovereignty claims, maintenance, planetary extractors (Task 13; runtime still in-memory).
CREATE TABLE IF NOT EXISTS sovereignty_claim (
    claim_id              VARCHAR(64) PRIMARY KEY,
    system_id             VARCHAR(64) NOT NULL UNIQUE,
    fleet_id              VARCHAR(64) NOT NULL,
    status                VARCHAR(32) NOT NULL,
    contestable           TINYINT(1) NOT NULL DEFAULT 0,
    command_id            VARCHAR(64) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS sovereignty_survey (
    system_id             VARCHAR(64) NOT NULL,
    fleet_id              VARCHAR(64) NOT NULL,
    completed_at          TIMESTAMP NOT NULL,
    command_id            VARCHAR(64) NOT NULL,
    PRIMARY KEY (system_id, fleet_id)
);

CREATE TABLE IF NOT EXISTS sovereignty_maintenance (
    system_id             VARCHAR(64) PRIMARY KEY,
    maintenance_units     INT NOT NULL DEFAULT 0,
    phase                 VARCHAR(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS planetary_extractor (
    extractor_id          VARCHAR(64) PRIMARY KEY,
    system_id             VARCHAR(64) NOT NULL,
    planet_id             VARCHAR(64) NOT NULL,
    output_item_id        VARCHAR(64) NOT NULL,
    remaining_units       BIGINT NOT NULL,
    orbital_online        TINYINT(1) NOT NULL DEFAULT 0
);
