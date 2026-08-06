-- 通道质量账本与犯罪事件（运行时权威表；种子通道定义仍可由应用目录引导）。
CREATE TABLE IF NOT EXISTS transit_link_mass_ledger (
    link_id VARCHAR(64) PRIMARY KEY,
    capacity_mass BIGINT NOT NULL,
    remaining_mass BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS pilot_location (
    pilot_id VARCHAR(64) PRIMARY KEY,
    system_id VARCHAR(64) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
);

CREATE TABLE IF NOT EXISTS crime_event (
    crime_id CHAR(36) PRIMARY KEY,
    system_id VARCHAR(64) NOT NULL,
    action_code VARCHAR(32) NOT NULL,
    actor_pilot_id VARCHAR(64) NOT NULL,
    response_force VARCHAR(16) NOT NULL,
    response_seconds INT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);

CREATE INDEX idx_crime_system_created ON crime_event (system_id, created_at);
