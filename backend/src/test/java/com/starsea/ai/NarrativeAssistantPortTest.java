package com.starsea.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NarrativeAssistantPortTest {

    @Test
    void defaultAdapterIsDisabled() {
        NarrativeAssistantPort port = new DisabledNarrativeAssistant();
        AiRejectedException ex = assertThrows(
                AiRejectedException.class,
                () -> port.suggestNarrative(new AssistantContext("pilot-1", "战斗结束，残骸含 mod-beam-t1", false))
        );
        assertEquals("AI_DISABLED", ex.code());
    }

    @Test
    void sanitizingAdapterRedactsAssetsAndCannotWriteState() {
        RecordingNarrativeAssistant inner = new RecordingNarrativeAssistant();
        NarrativeAssistantPort port = new SanitizingNarrativeAssistant(inner, true);
        AssistantSuggestion suggestion = port.suggestNarrative(
                new AssistantContext("pilot-1", "余额 12000 ISK，库存 ore-common x5，坐标 12.3,4.5", true)
        );
        assertTrue(suggestion.candidateText().contains("[REDACTED]"));
        assertFalse(suggestion.candidateText().contains("12000"));
        assertFalse(suggestion.candidateText().contains("ore-common"));
        assertFalse(suggestion.writesGameState());
        assertEquals(1, port.auditTrail().size());
        assertEquals("ok", port.auditTrail().getFirst().status());
    }

    @Test
    void disabledEvenWhenWrappedStillBlocks() {
        NarrativeAssistantPort port = new SanitizingNarrativeAssistant(new RecordingNarrativeAssistant(), false);
        AiRejectedException ex = assertThrows(
                AiRejectedException.class,
                () -> port.suggestNarrative(new AssistantContext("pilot-1", "hello", true))
        );
        assertEquals("AI_DISABLED", ex.code());
    }
}
