package com.starsea.shared.command;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/** MyBatis Mapper：在同一事务中保存待可靠投递的领域事件。 */
@Mapper
interface OutboxEventMapper {

    @Insert("INSERT INTO outbox_event (event_id, command_id, aggregate_id, event_type, rule_version, payload, "
            + "occurred_at, published_at, delivery_attempts, last_error) VALUES "
            + "(#{eventId}, #{commandId}, #{aggregateId}, #{eventType}, #{ruleVersion}, CAST(#{payload} AS JSON), "
            + "#{occurredAt}, NULL, 0, NULL)")
    int insert(OutboxEventRow row);
}
