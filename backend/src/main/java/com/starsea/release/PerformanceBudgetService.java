package com.starsea.release;

import java.util.ArrayList;
import java.util.List;

/**
 * 发布性能门禁：首屏 &lt;3s、命令 P95 &lt;300ms、星图 ≥45 FPS、HUD &lt;25%。
 */
public class PerformanceBudgetService {
    public static final long MAX_FIRST_PAINT_MS = 3_000;
    public static final long MAX_COMMAND_P95_MS = 300;
    public static final double MIN_STAR_MAP_FPS = 45.0;
    public static final double MAX_HUD_RATIO = 0.25;

    public PerformanceReport evaluate(PerformanceSample sample) {
        if (sample.firstPaintMs() < 0
                || sample.commandP95Ms() < 0
                || sample.starMapFps() < 0
                || sample.hudViewportRatio() < 0
                || sample.hudViewportRatio() > 1) {
            throw new ReleaseGateRejectedException("INVALID_SAMPLE", "Performance sample out of range");
        }
        List<String> violations = new ArrayList<>();
        if (sample.firstPaintMs() >= MAX_FIRST_PAINT_MS) {
            violations.add("FIRST_PAINT_ABOVE_3S");
        }
        if (sample.commandP95Ms() >= MAX_COMMAND_P95_MS) {
            violations.add("COMMAND_P95_ABOVE_300MS");
        }
        if (sample.starMapFps() < MIN_STAR_MAP_FPS) {
            violations.add("FPS_BELOW_45");
        }
        if (sample.hudViewportRatio() > MAX_HUD_RATIO) {
            violations.add("HUD_ABOVE_25_PERCENT");
        }
        return new PerformanceReport(violations.isEmpty(), List.copyOf(violations));
    }
}
