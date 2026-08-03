ALTER TABLE outbox_event
    ADD COLUMN delivery_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN last_error VARCHAR(1024) NULL,
    ADD INDEX idx_outbox_event_unpublished (published_at, occurred_at);
