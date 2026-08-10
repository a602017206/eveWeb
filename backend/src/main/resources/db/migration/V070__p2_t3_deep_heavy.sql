-- P2 T3 assembly, deep wormhole sites, heavy hull packaging (runtime still in-memory).
CREATE TABLE IF NOT EXISTS t3_ship_instance (
    instance_id           VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    hull_id               VARCHAR(64) NOT NULL,
    command_id            VARCHAR(64) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS t3_ship_subsystem (
    instance_id           VARCHAR(64) NOT NULL,
    subsystem_id          VARCHAR(64) NOT NULL,
    slot_index            INT NOT NULL,
    PRIMARY KEY (instance_id, slot_index)
);

CREATE TABLE IF NOT EXISTS deep_site_loot (
    loot_id               VARCHAR(64) PRIMARY KEY,
    system_id             VARCHAR(64) NOT NULL,
    pilot_id              VARCHAR(64) NOT NULL,
    item_id               VARCHAR(64) NOT NULL,
    quantity              BIGINT NOT NULL,
    command_id            VARCHAR(64) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS heavy_ship_instance (
    instance_id           VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    hull_id               VARCHAR(64) NOT NULL,
    ship_class            VARCHAR(32) NOT NULL,
    content_tier          VARCHAR(32) NOT NULL,
    command_id            VARCHAR(64) NOT NULL UNIQUE
);
