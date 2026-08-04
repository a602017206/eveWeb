package com.starsea.shared.command;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/** MyBatis Mapper：聚合版本的读取与 compare-and-set 推进。 */
@Mapper
interface CommandAggregateVersionMapper {

    @Select("SELECT player_id, version FROM command_aggregate_version WHERE player_id = #{playerId}")
    CommandAggregateVersionRow findByPlayerId(@Param("playerId") String playerId);

    @Insert("INSERT INTO command_aggregate_version (player_id, version) VALUES (#{playerId}, #{version})")
    int insert(CommandAggregateVersionRow row);

    @Update("UPDATE command_aggregate_version SET version = #{resultingVersion} "
            + "WHERE player_id = #{playerId} AND version = #{expectedVersion}")
    int advanceVersion(@Param("playerId") String playerId, @Param("expectedVersion") long expectedVersion,
                       @Param("resultingVersion") long resultingVersion);
}
