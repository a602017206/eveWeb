package com.starsea.shared.audit;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/** 将已通过校验的规则版本与领域写入建立不可变审计关联。 */
@Mapper
public interface ConfigVersionReferenceMapper {

    @Insert("INSERT INTO config_version_reference (reference_id, version_code, aggregate_type, aggregate_id, "
            + "actor_id, command_id, rule_version, created_at) VALUES "
            + "(#{referenceId}, #{versionCode}, #{aggregateType}, #{aggregateId}, #{actorId}, #{commandId}, "
            + "#{ruleVersion}, #{createdAt})")
    int insert(ConfigVersionReferenceRow row);
}
