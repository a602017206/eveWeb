package com.starsea.ai;

import java.util.ArrayList;
import java.util.List;

/** 测试/本地启用时的录音实现：仅回声脱敏摘要为候选叙事。 */
public final class RecordingNarrativeAssistant implements NarrativeAssistantPort {
    private final List<AiAuditEntry> audits = new ArrayList<>();

    @Override
    public AssistantSuggestion suggestNarrative(AssistantContext context) {
        String text = "叙事候选：" + context.eventSummary();
        return new AssistantSuggestion(text, "NARRATIVE", false, "v1-echo");
    }

    @Override
    public List<AiAuditEntry> auditTrail() {
        return List.copyOf(audits);
    }
}
