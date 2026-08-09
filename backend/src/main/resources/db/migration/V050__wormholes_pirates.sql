-- Wormhole entrances, mass ledger, pirate drops (Task 12; runtime still in-memory).
CREATE TABLE IF NOT EXISTS wormhole_system (
    system_id             VARCHAR(64) PRIMARY KEY,
    layer                 VARCHAR(16) NOT NULL,
    name_key              VARCHAR(128) NOT NULL,
    sovereignty_eligible  TINYINT(1) NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS wormhole_entrance (
    entrance_id           VARCHAR(64) PRIMARY KEY,
    from_system_id        VARCHAR(64) NOT NULL,
    to_system_id          VARCHAR(64) NOT NULL,
    mass_budget           BIGINT NOT NULL,
    remaining_mass        BIGINT NOT NULL,
    single_transit_mass_cap BIGINT NOT NULL,
    expires_at            TIMESTAMP NOT NULL,
    collapsed             TINYINT(1) NOT NULL DEFAULT 0,
    INDEX idx_wh_from (from_system_id),
    INDEX idx_wh_to (to_system_id)
);

CREATE TABLE IF NOT EXISTS wormhole_discovery (
    entrance_id           VARCHAR(64) NOT NULL,
    pilot_id              VARCHAR(64) NOT NULL,
    discovered_at         TIMESTAMP NOT NULL,
    command_id            VARCHAR(64) NOT NULL,
    PRIMARY KEY (entrance_id, pilot_id)
);

CREATE TABLE IF NOT EXISTS wormhole_structure_anchor (
    structure_id          VARCHAR(64) PRIMARY KEY,
    system_id             VARCHAR(64) NOT NULL,
    INDEX idx_wh_struct_sys (system_id)
);

CREATE TABLE IF NOT EXISTS pirate_boss_drop (
    drop_id               VARCHAR(64) PRIMARY KEY,
    boss_id               VARCHAR(64) NOT NULL,
    pilot_id              VARCHAR(64) NOT NULL,
    blueprint_item_id     VARCHAR(64) NOT NULL,
    part_item_id          VARCHAR(64) NOT NULL,
    command_id            VARCHAR(64) NOT NULL UNIQUE
);
