package com.starsea.ai;

import java.util.List;

public final class DisabledNarrativeAssistant implements NarrativeAssistantPort {
    @Override
    public AssistantSuggestion suggestNarrative(AssistantContext context) {
        throw new AiRejectedException("AI_DISABLED", "Narrative assistant is disabled by default");
    }

    @Override
    public List<AiAuditEntry> auditTrail() {
        return List.of();
    }
}
