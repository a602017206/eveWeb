-- 星系内天体与本域状态表（运行时一期仍内存权威；表为持久化预留）
CREATE TABLE IF NOT EXISTS local_celestial (
    celestial_id VARCHAR(64) PRIMARY KEY,
    system_id VARCHAR(64) NOT NULL,
    kind VARCHAR(32) NOT NULL,
    name_key VARCHAR(128) NOT NULL,
    pos_x DOUBLE NOT NULL,
    pos_y DOUBLE NOT NULL,
    structure_id VARCHAR(64) NULL,
    resource_node_id VARCHAR(64) NULL,
    services_json JSON NOT NULL
);

CREATE INDEX idx_local_celestial_system ON local_celestial (system_id);

CREATE TABLE IF NOT EXISTS pilot_local_state (
    pilot_id VARCHAR(64) PRIMARY KEY,
    system_id VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL,
    pos_x DOUBLE NOT NULL,
    pos_y DOUBLE NOT NULL,
    near_celestial_id VARCHAR(64) NULL,
    docked_structure_id VARCHAR(64) NULL,
    active_ship_id VARCHAR(64) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
