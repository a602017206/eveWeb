package com.starsea.ai;

public record AssistantSuggestion(
        String candidateText,
        String kind,
        boolean writesGameState,
        String promptTemplateVersion
) {
}
