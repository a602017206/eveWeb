-- Industry blueprints, jobs, and resource nodes (runtime authority remains in-memory for Task 8).
CREATE TABLE IF NOT EXISTS industry_blueprint_instance (
    instance_id           VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    blueprint_type_id     VARCHAR(64) NOT NULL,
    material_efficiency   INT NOT NULL DEFAULT 0,
    time_efficiency       INT NOT NULL DEFAULT 0,
    runs_remaining        INT NULL,
    is_copy               TINYINT(1) NOT NULL DEFAULT 0,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS industry_job (
    job_id                VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    blueprint_instance_id VARCHAR(64) NOT NULL,
    facility_id           VARCHAR(64) NOT NULL,
    output_item_id        VARCHAR(64) NOT NULL,
    output_quantity       BIGINT NOT NULL,
    status                VARCHAR(16) NOT NULL,
    start_command_id      VARCHAR(64) NOT NULL,
    claim_command_id      VARCHAR(64) NULL,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_industry_job_bp FOREIGN KEY (blueprint_instance_id)
        REFERENCES industry_blueprint_instance (instance_id)
);

CREATE TABLE IF NOT EXISTS industry_resource_node (
    node_id               VARCHAR(64) PRIMARY KEY,
    ore_item_id           VARCHAR(64) NOT NULL,
    richness              BIGINT NOT NULL,
    remaining             BIGINT NOT NULL,
    is_gas                TINYINT(1) NOT NULL DEFAULT 0
);
