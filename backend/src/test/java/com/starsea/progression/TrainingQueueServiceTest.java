package com.starsea.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TrainingQueueServiceTest {

    private TrainingQueueService service;

    @BeforeEach
    void setUp() {
        service = new TrainingQueueService(SkillCatalog.p0());
    }

    @Test
    void rejectsEnqueueWhenPrerequisiteMissing() {
        ProgressionRejectedException ex = assertThrows(
                ProgressionRejectedException.class,
                () -> service.enqueue("pilot-1", "skill.destroyer.yaohuan", 1, UUID.randomUUID().toString())
        );
        assertEquals("PREREQUISITE", ex.code());
    }

    @Test
    void singleQueueCompletesLevelOnceAcrossRestart() {
        String commandId = UUID.randomUUID().toString();
        service.enqueue("pilot-1", "skill.frigate.yaohuan", 1, commandId);
        Instant doneAt = Instant.parse("2026-08-07T06:00:00Z");
        TrainingEntry completed = service.completeDue("pilot-1", doneAt);
        assertEquals(1, completed.trainedLevel());
        assertEquals(1, service.level("pilot-1", "skill.frigate.yaohuan"));

        // 模拟进程重启：新服务实例注入同一账本快照
        TrainingQueueService restarted = new TrainingQueueService(SkillCatalog.p0(), service.snapshot());
        TrainingEntry again = restarted.completeDue("pilot-1", doneAt.plusSeconds(3600));
        assertTrue(again == null || again.trainedLevel() == 1);
        assertEquals(1, restarted.level("pilot-1", "skill.frigate.yaohuan"));
        assertEquals(1, restarted.completionCount("pilot-1", "skill.frigate.yaohuan", 1));
    }

    @Test
    void sameCommandIdDoesNotDoubleEnqueue() {
        String commandId = UUID.randomUUID().toString();
        service.grant("pilot-1", "skill.frigate.yaohuan", 2);
        service.enqueue("pilot-1", "skill.destroyer.yaohuan", 1, commandId);
        service.enqueue("pilot-1", "skill.destroyer.yaohuan", 1, commandId);
        assertEquals(1, service.queueSize("pilot-1"));
    }

    @Test
    void rejectsLevelAboveFive() {
        service.grant("pilot-1", "skill.frigate.yaohuan", 5);
        ProgressionRejectedException ex = assertThrows(
                ProgressionRejectedException.class,
                () -> service.enqueue("pilot-1", "skill.frigate.yaohuan", 6, UUID.randomUUID().toString())
        );
        assertEquals("LEVEL_CAP", ex.code());
    }
}
