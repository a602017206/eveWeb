-- Service modules, fuel ledger, ACL, reinforcement campaigns (Task 10; runtime still in-memory).
CREATE TABLE IF NOT EXISTS structure_service_instance (
    instance_id           VARCHAR(64) PRIMARY KEY,
    structure_id          VARCHAR(64) NOT NULL,
    service_type          VARCHAR(32) NOT NULL,
    status                VARCHAR(32) NOT NULL,
    fuel_priority         INT NOT NULL,
    power_draw            INT NOT NULL,
    bandwidth_draw        INT NOT NULL,
    INDEX idx_svc_structure (structure_id)
);

CREATE TABLE IF NOT EXISTS structure_fuel_ledger (
    structure_id          VARCHAR(64) PRIMARY KEY,
    fuel_units            BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS structure_acl (
    structure_id          VARCHAR(64) NOT NULL,
    pilot_id              VARCHAR(64) NOT NULL,
    role                  VARCHAR(32) NOT NULL,
    PRIMARY KEY (structure_id, pilot_id)
);

CREATE TABLE IF NOT EXISTS reinforcement_campaign (
    campaign_id           VARCHAR(64) PRIMARY KEY,
    structure_id          VARCHAR(64) NOT NULL,
    phase                 VARCHAR(16) NOT NULL,
    outcome               VARCHAR(16) NOT NULL,
    shield_triggered      TINYINT(1) NOT NULL DEFAULT 0,
    armor_triggered       TINYINT(1) NOT NULL DEFAULT 0,
    structure_triggered   TINYINT(1) NOT NULL DEFAULT 0,
    shield_hp             BIGINT NOT NULL,
    armor_hp              BIGINT NOT NULL,
    structure_hp          BIGINT NOT NULL,
    INDEX idx_campaign_structure (structure_id)
);
