package com.starsea.progression;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public record ProgressionSnapshot(
        Map<String, Map<String, Integer>> levels,
        Map<String, List<TrainingEntry>> queues,
        Map<String, TrainingEntry> byCommand,
        Map<String, AtomicInteger> completionCounts
) {
}
