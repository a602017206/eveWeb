package com.starsea.shared.command;

import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/commands")
class CommandController {
    private final CommandReceiptService commandReceiptService;

    CommandController(CommandReceiptService commandReceiptService) {
        this.commandReceiptService = commandReceiptService;
    }

    @PostMapping("/{type}")
    CommandReceipt receive(@PathVariable String type, @RequestBody CommandRequest request) {
        return commandReceiptService.receive(new CommandEnvelope(request.playerId(), request.commandId(),
                request.expectedVersion(), request.ruleVersion(), type, request.payload().toString()));
    }

    @ExceptionHandler(CommandIdConflictException.class)
    ProblemDetail commandIdConflict(CommandIdConflictException exception) {
        var problem = ProblemDetail.forStatus(409);
        problem.setType(java.net.URI.create("urn:starsea:command-id-conflict"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    @ExceptionHandler(OptimisticVersionException.class)
    ProblemDetail staleVersion(OptimisticVersionException exception) {
        var problem = ProblemDetail.forStatus(409);
        problem.setType(java.net.URI.create("urn:starsea:stale-version"));
        problem.setDetail(exception.getMessage());
        return problem;
    }

    record CommandRequest(String playerId, UUID commandId, long expectedVersion, String ruleVersion, JsonNode payload) {
    }
}
