package com.starsea.ai;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 脱敏包装器：剥离 ISK/库存/坐标等敏感片段；输出永远 writesGameState=false。
 */
public final class SanitizingNarrativeAssistant implements NarrativeAssistantPort {
    private final NarrativeAssistantPort delegate;
    private final boolean enabled;
    private final List<AiAuditEntry> audits = new CopyOnWriteArrayList<>();

    public SanitizingNarrativeAssistant(NarrativeAssistantPort delegate, boolean enabled) {
        this.delegate = delegate;
        this.enabled = enabled;
    }

    @Override
    public AssistantSuggestion suggestNarrative(AssistantContext context) {
        if (!enabled) {
            audits.add(new AiAuditEntry(context.pilotId(), hash(context.eventSummary()), "", "disabled", "none"));
            throw new AiRejectedException("AI_DISABLED", "Narrative assistant is disabled by default");
        }
        String sanitized = sanitize(context.eventSummary());
        AssistantSuggestion raw = delegate.suggestNarrative(
                new AssistantContext(context.pilotId(), sanitized, true)
        );
        AssistantSuggestion safe = new AssistantSuggestion(
                sanitize(raw.candidateText()),
                raw.kind(),
                false,
                raw.promptTemplateVersion()
        );
        audits.add(new AiAuditEntry(
                context.pilotId(),
                hash(context.eventSummary()),
                hash(safe.candidateText()),
                "ok",
                "sanitizing-wrapper"
        ));
        return safe;
    }

    @Override
    public List<AiAuditEntry> auditTrail() {
        return List.copyOf(audits);
    }

    static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        String text = input;
        text = text.replaceAll("(?i)\\b\\d+\\s*ISK\\b", "[REDACTED]");
        text = text.replaceAll("(?i)余额\\s*\\d+", "余额 [REDACTED]");
        text = text.replaceAll("(?i)库存\\s+[\\w-]+\\s*x\\d+", "库存 [REDACTED]");
        text = text.replaceAll("(?i)\\bore-common\\b", "[REDACTED]");
        text = text.replaceAll("(?i)坐标\\s*[\\d.,\\s-]+", "坐标 [REDACTED]");
        text = text.replaceAll("\\b\\d{2,}\\b", "[REDACTED]");
        return text;
    }

    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes).substring(0, 16);
        } catch (Exception ex) {
            return "hash-error";
        }
    }
}
