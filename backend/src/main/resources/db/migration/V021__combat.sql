-- Combat wreck / insurance ledger placeholders (runtime authority remains in-memory for Task 7).
CREATE TABLE IF NOT EXISTS combat_engagement (
    command_id          VARCHAR(64) PRIMARY KEY,
    seed                BIGINT NOT NULL,
    attacker_id         VARCHAR(64) NOT NULL,
    defender_id         VARCHAR(64) NOT NULL,
    destroyed           TINYINT(1) NOT NULL DEFAULT 0,
    insurance_payout    BIGINT NOT NULL DEFAULT 0,
    loot_json           JSON NULL,
    log_json            JSON NULL,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS combat_loot_grant (
    command_id          VARCHAR(64) NOT NULL,
    item_id             VARCHAR(64) NOT NULL,
    quantity            BIGINT NOT NULL,
    granted_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (command_id, item_id),
    CONSTRAINT fk_combat_loot_command FOREIGN KEY (command_id) REFERENCES combat_engagement (command_id)
);
