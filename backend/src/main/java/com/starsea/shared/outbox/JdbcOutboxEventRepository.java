package com.starsea.shared.outbox;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** db profile 的 Outbox JDBC 适配器；查询仅暴露尚未发布的已提交事件。 */
@Repository
@Profile("db")
class JdbcOutboxEventRepository implements OutboxEventRepository {
    private final JdbcTemplate jdbcTemplate;

    JdbcOutboxEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<OutboxEvent> findUnpublished(int limit) {
        return jdbcTemplate.query("SELECT event_id, command_id, aggregate_id, event_type, rule_version, payload, "
                        + "occurred_at FROM outbox_event WHERE published_at IS NULL ORDER BY occurred_at LIMIT ?", (row, index) ->
                new OutboxEvent(UUID.fromString(row.getString("event_id")), UUID.fromString(row.getString("command_id")),
                        row.getString("aggregate_id"), row.getString("event_type"), row.getString("rule_version"),
                        row.getString("payload"), row.getTimestamp("occurred_at").toInstant()), limit);
    }

    @Override
    public void markPublished(UUID eventId, Instant publishedAt) {
        jdbcTemplate.update("UPDATE outbox_event SET published_at = ? WHERE event_id = ? AND published_at IS NULL",
                Timestamp.from(publishedAt), eventId.toString());
    }
}
