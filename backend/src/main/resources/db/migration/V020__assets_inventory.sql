-- 资产目录与库存账本表结构；P0 运行时仍可用内存目录引导，表供后续持久化。
CREATE TABLE IF NOT EXISTS hull_definition (
    hull_id VARCHAR(64) PRIMARY KEY,
    name_key VARCHAR(128) NOT NULL,
    civilization VARCHAR(32) NOT NULL,
    ship_class VARCHAR(32) NOT NULL,
    role_code VARCHAR(32) NOT NULL,
    high_slots INT NOT NULL,
    mid_slots INT NOT NULL,
    low_slots INT NOT NULL,
    rig_slots INT NOT NULL,
    power_grid INT NOT NULL,
    cpu INT NOT NULL,
    cargo_capacity BIGINT NOT NULL,
    mass BIGINT NOT NULL,
    insurance_baseline BIGINT NOT NULL,
    blueprint_id VARCHAR(64) NOT NULL,
    defense_json JSON NOT NULL,
    skills_json JSON NOT NULL
);

CREATE TABLE IF NOT EXISTS module_definition (
    module_id VARCHAR(64) PRIMARY KEY,
    name_key VARCHAR(128) NOT NULL,
    slot_type VARCHAR(16) NOT NULL,
    power_grid INT NOT NULL,
    cpu INT NOT NULL,
    blueprint_id VARCHAR(64) NOT NULL,
    defense_json JSON NOT NULL,
    skills_json JSON NOT NULL
);

CREATE TABLE IF NOT EXISTS inventory_stack (
    owner_id VARCHAR(64) NOT NULL,
    container_id VARCHAR(64) NOT NULL,
    item_id VARCHAR(64) NOT NULL,
    quantity BIGINT NOT NULL,
    blueprint_or_config_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (owner_id, container_id, item_id)
);

CREATE TABLE IF NOT EXISTS fitted_ship (
    ship_instance_id VARCHAR(64) PRIMARY KEY,
    owner_id VARCHAR(64) NOT NULL,
    hull_id VARCHAR(64) NOT NULL,
    used_power_grid INT NOT NULL,
    used_cpu INT NOT NULL,
    modules_json JSON NOT NULL
);
