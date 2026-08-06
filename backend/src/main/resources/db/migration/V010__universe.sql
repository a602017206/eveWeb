-- 宇宙图定义表：权威坐标与通道元数据；名称仅存 i18n key。
CREATE TABLE IF NOT EXISTS system_definition (
    system_id VARCHAR(64) PRIMARY KEY,
    name_key VARCHAR(128) NOT NULL,
    security DECIMAL(3, 1) NOT NULL,
    region_tier VARCHAR(32) NOT NULL,
    pos_x DOUBLE NOT NULL,
    pos_y DOUBLE NOT NULL,
    pos_z DOUBLE NOT NULL,
    market_type VARCHAR(32) NOT NULL,
    building_permit BOOLEAN NOT NULL,
    sovereignty_eligible BOOLEAN NOT NULL,
    tags_json JSON NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS transit_link_definition (
    link_id VARCHAR(64) PRIMARY KEY,
    from_system_id VARCHAR(64) NOT NULL,
    to_system_id VARCHAR(64) NOT NULL,
    link_type VARCHAR(32) NOT NULL,
    visibility VARCHAR(16) NOT NULL,
    ship_class_cap VARCHAR(32) NOT NULL,
    single_mass_cap BIGINT NOT NULL,
    remaining_mass BIGINT NOT NULL,
    stability DOUBLE NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_transit_from FOREIGN KEY (from_system_id) REFERENCES system_definition (system_id),
    CONSTRAINT fk_transit_to FOREIGN KEY (to_system_id) REFERENCES system_definition (system_id)
);

CREATE INDEX idx_transit_from ON transit_link_definition (from_system_id);
CREATE INDEX idx_transit_to ON transit_link_definition (to_system_id);
