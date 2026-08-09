package com.starsea.release;

/** 性能采样：首屏毫秒、命令 P95 毫秒、星图 FPS、HUD 占比 0–1。 */
public record PerformanceSample(
        long firstPaintMs,
        long commandP95Ms,
        double starMapFps,
        double hudViewportRatio
) {
}
