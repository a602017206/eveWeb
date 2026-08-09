package com.starsea.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PerformanceBudgetServiceTest {

    @Test
    void passesWhenAllBudgetsMet() {
        PerformanceBudgetService service = new PerformanceBudgetService();
        PerformanceSample sample = new PerformanceSample(2_500, 180, 48.0, 0.22);
        PerformanceReport report = service.evaluate(sample);
        assertTrue(report.passed());
        assertTrue(report.violations().isEmpty());
    }

    @Test
    void failsWhenHudOrFpsOutOfBudget() {
        PerformanceBudgetService service = new PerformanceBudgetService();
        PerformanceSample sample = new PerformanceSample(2_000, 200, 30.0, 0.40);
        PerformanceReport report = service.evaluate(sample);
        assertFalse(report.passed());
        assertTrue(report.violations().contains("FPS_BELOW_45"));
        assertTrue(report.violations().contains("HUD_ABOVE_25_PERCENT"));
    }

    @Test
    void rejectsNegativeOrImpossibleSamples() {
        PerformanceBudgetService service = new PerformanceBudgetService();
        ReleaseGateRejectedException ex = assertThrows(
                ReleaseGateRejectedException.class,
                () -> service.evaluate(new PerformanceSample(-1, 100, 50, 0.1))
        );
        assertEquals("INVALID_SAMPLE", ex.code());
    }
}
