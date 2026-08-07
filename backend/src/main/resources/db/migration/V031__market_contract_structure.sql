-- Regional market, transport contracts, and structure hulls (runtime authority in-memory for Task 9).
CREATE TABLE IF NOT EXISTS market_order (
    order_id              VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    station_id            VARCHAR(64) NOT NULL,
    item_id               VARCHAR(64) NOT NULL,
    side                  VARCHAR(8) NOT NULL,
    quantity              BIGINT NOT NULL,
    remaining             BIGINT NOT NULL,
    price                 BIGINT NOT NULL,
    placed_at_epoch_ms    BIGINT NOT NULL,
    command_id            VARCHAR(64) NOT NULL,
    INDEX idx_market_book (station_id, item_id, side, price, placed_at_epoch_ms)
);

CREATE TABLE IF NOT EXISTS wallet_ledger (
    owner_id              VARCHAR(64) PRIMARY KEY,
    balance               BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS transport_contract (
    contract_id           VARCHAR(64) PRIMARY KEY,
    issuer_id             VARCHAR(64) NOT NULL,
    carrier_id            VARCHAR(64) NULL,
    origin_station_id     VARCHAR(64) NOT NULL,
    destination_station_id VARCHAR(64) NOT NULL,
    item_id               VARCHAR(64) NOT NULL,
    quantity              BIGINT NOT NULL,
    deposit               BIGINT NOT NULL,
    freight               BIGINT NOT NULL,
    volume                BIGINT NOT NULL,
    status                VARCHAR(16) NOT NULL,
    create_command_id     VARCHAR(64) NOT NULL
);

CREATE TABLE IF NOT EXISTS structure_hull (
    structure_id          VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    structure_class       VARCHAR(32) NOT NULL,
    status                VARCHAR(32) NOT NULL,
    system_id             VARCHAR(64) NULL,
    system_security       DOUBLE NOT NULL DEFAULT 0,
    enabled_services_json JSON NULL,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
