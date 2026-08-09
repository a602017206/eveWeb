# Release gates and AI audit placeholders (Task 14; runtime still in-memory).
CREATE TABLE IF NOT EXISTS performance_sample (
    sample_id             VARCHAR(64) PRIMARY KEY,
    first_paint_ms        BIGINT NOT NULL,
    command_p95_ms        BIGINT NOT NULL,
    star_map_fps          DOUBLE NOT NULL,
    hud_viewport_ratio    DOUBLE NOT NULL,
    passed                TINYINT(1) NOT NULL,
    recorded_at           TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS content_release_metrics (
    metric_id             VARCHAR(64) PRIMARY KEY,
    ship_loss_battles     INT NOT NULL,
    manufacturing_fulfillment_rate DOUBLE NOT NULL,
    regional_trade_fills  INT NOT NULL,
    daily_active_pilots   INT NOT NULL,
    recorded_at           TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS ai_audit_entry (
    audit_id              VARCHAR(64) PRIMARY KEY,
    pilot_id              VARCHAR(64) NOT NULL,
    input_hash            VARCHAR(64) NOT NULL,
    output_hash           VARCHAR(64) NOT NULL,
    status                VARCHAR(32) NOT NULL,
    provider              VARCHAR(64) NOT NULL,
    recorded_at           TIMESTAMP NOT NULL
);
