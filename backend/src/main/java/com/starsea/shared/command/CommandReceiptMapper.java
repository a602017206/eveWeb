package com.starsea.shared.command;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** MyBatis Mapper：按玩家域查询和写入幂等回执。 */
@Mapper
interface CommandReceiptMapper {

    @Select("SELECT player_id, command_id, payload_fingerprint, expected_version, resulting_version, "
            + "rule_version, status, accepted_at FROM command_receipt "
            + "WHERE player_id = #{playerId} AND command_id = #{commandId}")
    CommandReceiptRow findByPlayerAndCommand(@Param("playerId") String playerId,
                                             @Param("commandId") String commandId);

    @Insert("INSERT INTO command_receipt (player_id, command_id, payload_fingerprint, expected_version, "
            + "resulting_version, rule_version, status, accepted_at) VALUES "
            + "(#{playerId}, #{commandId}, #{payloadFingerprint}, #{expectedVersion}, #{resultingVersion}, "
            + "#{ruleVersion}, #{status}, #{acceptedAt})")
    int insert(CommandReceiptRow row);
}
