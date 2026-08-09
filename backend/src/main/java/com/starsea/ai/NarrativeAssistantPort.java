package com.starsea.ai;

import java.util.List;

/**
 * Spring AI 叙事口子：仅建议/候选文本，默认禁用，不得写游戏状态。
 */
public interface NarrativeAssistantPort {
    AssistantSuggestion suggestNarrative(AssistantContext context);

    List<AiAuditEntry> auditTrail();
}
