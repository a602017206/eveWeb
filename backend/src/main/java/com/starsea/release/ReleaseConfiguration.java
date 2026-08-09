package com.starsea.release;

import com.starsea.ai.AiRejectedException;
import com.starsea.ai.AssistantContext;
import com.starsea.ai.AssistantSuggestion;
import com.starsea.ai.DisabledNarrativeAssistant;
import com.starsea.ai.NarrativeAssistantPort;
import com.starsea.ai.RecordingNarrativeAssistant;
import com.starsea.ai.SanitizingNarrativeAssistant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Configuration
class ReleaseConfiguration {
    @Bean
    PerformanceBudgetService performanceBudgetService() {
        return new PerformanceBudgetService();
    }

    @Bean
    ContentReleaseGate contentReleaseGate() {
        return new ContentReleaseGate(ReleaseGateCatalog.defaults());
    }

    @Bean
    NarrativeAssistantPort narrativeAssistantPort(
            @Value("${starsea.ai.enabled:false}") boolean enabled
    ) {
        NarrativeAssistantPort inner = enabled ? new RecordingNarrativeAssistant() : new DisabledNarrativeAssistant();
        return new SanitizingNarrativeAssistant(inner, enabled);
    }
}

@RestController
@RequestMapping("/api/v1/release")
class ReleaseController {
    private final PerformanceBudgetService performance;
    private final ContentReleaseGate gates;
    private final NarrativeAssistantPort assistant;

    ReleaseController(
            PerformanceBudgetService performance,
            ContentReleaseGate gates,
            NarrativeAssistantPort assistant
    ) {
        this.performance = performance;
        this.gates = gates;
        this.assistant = assistant;
    }

    @PostMapping("/performance/evaluate")
    PerformanceReport evaluate(@RequestBody PerformanceSample sample) {
        return performance.evaluate(sample);
    }

    @PostMapping("/gates/metrics")
    Map<String, Object> recordMetrics(@RequestBody ReleaseMetrics metrics) {
        gates.recordMetrics(metrics);
        return Map.of(
                "p2", gates.isUnlocked(ContentTier.P2_HEAVY),
                "p3", gates.isUnlocked(ContentTier.P3_CAPITAL),
                "metrics", gates.currentMetrics()
        );
    }

    @GetMapping("/gates")
    Map<String, Object> gateStatus() {
        return Map.of(
                "p0", true,
                "p1", gates.isUnlocked(ContentTier.P1_EXPANSION),
                "p2", gates.isUnlocked(ContentTier.P2_HEAVY),
                "p3", gates.isUnlocked(ContentTier.P3_CAPITAL),
                "thresholds", ReleaseGateCatalog.all()
        );
    }

    @PostMapping("/ai/suggest")
    AssistantSuggestion suggest(@RequestBody SuggestRequest request) {
        return assistant.suggestNarrative(new AssistantContext(
                request.pilotId() == null ? "local-pilot" : request.pilotId(),
                request.eventSummary() == null ? "" : request.eventSummary(),
                false
        ));
    }

    @PostMapping("/demo/gates")
    Map<String, Object> demo(@RequestBody(required = false) DemoRequest request) {
        PerformanceSample sample = request == null || request.sample() == null
                ? new PerformanceSample(2_400, 160, 52.0, 0.18)
                : request.sample();
        PerformanceReport report = performance.evaluate(sample);
        ReleaseMetrics metrics = request == null || request.metrics() == null
                ? new ReleaseMetrics(120, 0.92, 80, 200)
                : request.metrics();
        gates.recordMetrics(metrics);

        String aiStatus;
        try {
            assistant.suggestNarrative(new AssistantContext("local-pilot", "战斗结束", false));
            aiStatus = "UNEXPECTED_ENABLED";
        } catch (AiRejectedException ex) {
            aiStatus = ex.code();
        }

        return Map.of(
                "performancePassed", report.passed(),
                "performanceViolations", report.violations(),
                "p2Unlocked", gates.isUnlocked(ContentTier.P2_HEAVY),
                "p3Unlocked", gates.isUnlocked(ContentTier.P3_CAPITAL),
                "aiStatus", aiStatus,
                "aiAudits", assistant.auditTrail().size()
        );
    }

    @ExceptionHandler(ReleaseGateRejectedException.class)
    ProblemDetail releaseRejected(ReleaseGateRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    @ExceptionHandler(AiRejectedException.class)
    ProblemDetail aiRejected(AiRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    record SuggestRequest(String pilotId, String eventSummary) {
    }

    record DemoRequest(PerformanceSample sample, ReleaseMetrics metrics) {
    }
}
