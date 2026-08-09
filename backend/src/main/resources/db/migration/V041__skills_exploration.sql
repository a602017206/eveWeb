-- Skills, signatures, and T2 invention ledgers (Task 11; runtime still in-memory).
CREATE TABLE IF NOT EXISTS skill_definition (
    skill_id              VARCHAR(64) PRIMARY KEY,
    cluster               VARCHAR(32) NOT NULL,
    max_level             INT NOT NULL DEFAULT 5,
    base_seconds_per_level BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS skill_prerequisite (
    skill_id              VARCHAR(64) NOT NULL,
    requires_skill_id     VARCHAR(64) NOT NULL,
    min_level             INT NOT NULL,
    PRIMARY KEY (skill_id, requires_skill_id)
);

CREATE TABLE IF NOT EXISTS pilot_skill_level (
    pilot_id              VARCHAR(64) NOT NULL,
    skill_id              VARCHAR(64) NOT NULL,
    level                 INT NOT NULL,
    PRIMARY KEY (pilot_id, skill_id)
);

CREATE TABLE IF NOT EXISTS training_queue_entry (
    entry_id              VARCHAR(64) PRIMARY KEY,
    pilot_id              VARCHAR(64) NOT NULL,
    skill_id              VARCHAR(64) NOT NULL,
    target_level          INT NOT NULL,
    started_at            TIMESTAMP NOT NULL,
    finishes_at           TIMESTAMP NOT NULL,
    command_id            VARCHAR(64) NOT NULL UNIQUE,
    completed             TINYINT(1) NOT NULL DEFAULT 0,
    INDEX idx_train_pilot (pilot_id)
);

CREATE TABLE IF NOT EXISTS training_completion_ledger (
    pilot_id              VARCHAR(64) NOT NULL,
    skill_id              VARCHAR(64) NOT NULL,
    target_level          INT NOT NULL,
    completion_count      INT NOT NULL DEFAULT 0,
    PRIMARY KEY (pilot_id, skill_id, target_level)
);

CREATE TABLE IF NOT EXISTS cosmic_signature (
    signature_id          VARCHAR(64) PRIMARY KEY,
    system_id             VARCHAR(64) NOT NULL,
    signature_type        VARCHAR(16) NOT NULL,
    warp_x                DOUBLE NOT NULL,
    warp_y                DOUBLE NOT NULL,
    warp_z                DOUBLE NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS scan_progress (
    pilot_id              VARCHAR(64) NOT NULL,
    signature_id          VARCHAR(64) NOT NULL,
    progress_percent      INT NOT NULL,
    command_id            VARCHAR(64) NULL,
    PRIMARY KEY (pilot_id, signature_id)
);

CREATE TABLE IF NOT EXISTS invention_job (
    job_id                VARCHAR(64) PRIMARY KEY,
    owner_id              VARCHAR(64) NOT NULL,
    recipe_id             VARCHAR(64) NOT NULL,
    outcome               VARCHAR(16) NOT NULL,
    output_runs           INT NOT NULL DEFAULT 0,
    command_id            VARCHAR(64) NOT NULL UNIQUE,
    INDEX idx_inv_owner (owner_id)
);
