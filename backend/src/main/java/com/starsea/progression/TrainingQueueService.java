package com.starsea.progression;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 单队列技能训练：1–5 级，前置校验，完成幂等（跨重启同一账本不重复发级）。
 */
public class TrainingQueueService {
    private final Map<String, SkillDefinition> catalog;
    private final Map<String, Map<String, Integer>> levels = new ConcurrentHashMap<>();
    private final Map<String, List<TrainingEntry>> queues = new ConcurrentHashMap<>();
    private final Map<String, TrainingEntry> byCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> completionCounts = new ConcurrentHashMap<>();

    public TrainingQueueService(Map<String, SkillDefinition> catalog) {
        this.catalog = Map.copyOf(catalog);
    }

    public TrainingQueueService(Map<String, SkillDefinition> catalog, ProgressionSnapshot snapshot) {
        this(catalog);
        levels.putAll(snapshot.levels());
        queues.putAll(snapshot.queues());
        completionCounts.putAll(snapshot.completionCounts());
        byCommand.putAll(snapshot.byCommand());
    }

    public void grant(String pilotId, String skillId, int level) {
        levels.computeIfAbsent(pilotId, ignored -> new ConcurrentHashMap<>()).put(skillId, level);
    }

    public int level(String pilotId, String skillId) {
        return levels.getOrDefault(pilotId, Map.of()).getOrDefault(skillId, 0);
    }

    public TrainingEntry enqueue(String pilotId, String skillId, int targetLevel, String commandId) {
        TrainingEntry cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        SkillDefinition definition = catalog.get(skillId);
        if (definition == null) {
            throw new ProgressionRejectedException("UNKNOWN_SKILL", "Unknown skill " + skillId);
        }
        if (targetLevel < 1 || targetLevel > definition.maxLevel()) {
            throw new ProgressionRejectedException("LEVEL_CAP", "Level must be 1.." + definition.maxLevel());
        }
        int current = level(pilotId, skillId);
        if (targetLevel != current + 1) {
            throw new ProgressionRejectedException("LEVEL_ORDER", "Must train next level only");
        }
        for (SkillPrerequisite prerequisite : definition.prerequisites()) {
            if (level(pilotId, prerequisite.skillId()) < prerequisite.minLevel()) {
                throw new ProgressionRejectedException("PREREQUISITE", "Missing " + prerequisite.skillId());
            }
        }
        List<TrainingEntry> queue = queues.computeIfAbsent(pilotId, ignored -> new ArrayList<>());
        if (queue.stream().anyMatch(entry -> !entry.completed())) {
            throw new ProgressionRejectedException("QUEUE_BUSY", "Single training queue only");
        }

        Instant started = Instant.parse("2026-08-07T05:00:00Z");
        long seconds = definition.baseSecondsPerLevel() * targetLevel;
        TrainingEntry entry = new TrainingEntry(
                "trn-" + UUID.randomUUID(),
                pilotId,
                skillId,
                targetLevel,
                current,
                started,
                started.plusSeconds(seconds),
                commandId,
                false
        );
        queue.add(entry);
        byCommand.put(commandId, entry);
        return entry;
    }

    public TrainingEntry completeDue(String pilotId, Instant now) {
        List<TrainingEntry> queue = queues.getOrDefault(pilotId, List.of());
        for (int index = 0; index < queue.size(); index++) {
            TrainingEntry entry = queue.get(index);
            if (entry.completed() || now.isBefore(entry.finishesAt())) {
                continue;
            }
            String key = completionKey(pilotId, entry.skillId(), entry.targetLevel());
            if (completionCounts.computeIfAbsent(key, ignored -> new AtomicInteger()).get() > 0) {
                TrainingEntry already = new TrainingEntry(
                        entry.entryId(),
                        entry.pilotId(),
                        entry.skillId(),
                        entry.targetLevel(),
                        entry.targetLevel(),
                        entry.startedAt(),
                        entry.finishesAt(),
                        entry.commandId(),
                        true
                );
                queue.set(index, already);
                return already;
            }
            grant(pilotId, entry.skillId(), entry.targetLevel());
            completionCounts.computeIfAbsent(key, ignored -> new AtomicInteger()).incrementAndGet();
            TrainingEntry completed = new TrainingEntry(
                    entry.entryId(),
                    entry.pilotId(),
                    entry.skillId(),
                    entry.targetLevel(),
                    entry.targetLevel(),
                    entry.startedAt(),
                    entry.finishesAt(),
                    entry.commandId(),
                    true
            );
            queue.set(index, completed);
            byCommand.put(entry.commandId(), completed);
            return completed;
        }
        return null;
    }

    public int queueSize(String pilotId) {
        return (int) queues.getOrDefault(pilotId, List.of()).stream().filter(entry -> !entry.completed()).count();
    }

    public int completionCount(String pilotId, String skillId, int level) {
        AtomicInteger count = completionCounts.get(completionKey(pilotId, skillId, level));
        return count == null ? 0 : count.get();
    }

    public ProgressionSnapshot snapshot() {
        Map<String, Map<String, Integer>> levelCopy = new HashMap<>();
        levels.forEach((pilot, skills) -> levelCopy.put(pilot, new HashMap<>(skills)));
        Map<String, List<TrainingEntry>> queueCopy = new HashMap<>();
        queues.forEach((pilot, entries) -> queueCopy.put(pilot, new ArrayList<>(entries)));
        Map<String, AtomicInteger> completionCopy = new HashMap<>();
        completionCounts.forEach((key, value) -> completionCopy.put(key, new AtomicInteger(value.get())));
        return new ProgressionSnapshot(levelCopy, queueCopy, Map.copyOf(byCommand), completionCopy);
    }

    private static String completionKey(String pilotId, String skillId, int level) {
        return pilotId + "|" + skillId + "|" + level;
    }
}
