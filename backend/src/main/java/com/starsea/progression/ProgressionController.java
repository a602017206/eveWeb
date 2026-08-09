package com.starsea.progression;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/progression")
class ProgressionController {
    private final TrainingQueueService training;

    ProgressionController(TrainingQueueService training) {
        this.training = training;
    }

    @GetMapping("/skills")
    Collection<SkillDefinition> skills() {
        return SkillCatalog.all();
    }

    @GetMapping("/pilots/{pilotId}/skills/{skillId}")
    Map<String, Object> level(@PathVariable String pilotId, @PathVariable String skillId) {
        return Map.of("pilotId", pilotId, "skillId", skillId, "level", training.level(pilotId, skillId));
    }

    @PostMapping("/train")
    TrainingEntry train(@RequestBody TrainRequest request) {
        return training.enqueue(
                request.pilotId(),
                request.skillId(),
                request.targetLevel(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/pilots/{pilotId}/complete-due")
    Map<String, Object> completeDue(@PathVariable String pilotId, @RequestBody(required = false) CompleteRequest request) {
        Instant now = request == null || request.now() == null
                ? Instant.parse("2026-08-07T12:00:00Z")
                : Instant.parse(request.now());
        TrainingEntry entry = training.completeDue(pilotId, now);
        return Map.of(
                "completed", entry != null,
                "entry", entry == null ? Map.of() : entry,
                "queueSize", training.queueSize(pilotId)
        );
    }

    @ExceptionHandler(ProgressionRejectedException.class)
    ProblemDetail rejected(ProgressionRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record TrainRequest(String pilotId, String skillId, int targetLevel, String commandId) {
    }

    record CompleteRequest(String now) {
    }
}
