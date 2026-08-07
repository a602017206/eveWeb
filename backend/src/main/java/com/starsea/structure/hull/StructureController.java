package com.starsea.structure.hull;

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
@RequestMapping("/api/v1/structures")
class StructureController {
    private final StructureAnchorService structures;

    StructureController(StructureAnchorService structures) {
        this.structures = structures;
    }

    @GetMapping("/catalog")
    Collection<StructureDefinition> catalog() {
        return StructureSeed.catalog().values();
    }

    @PostMapping("/package")
    StructureHull packageHull(@RequestBody PackageRequest request) {
        return structures.packageHull(
                request.ownerId(),
                request.structureClass(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/{structureId}/anchor")
    StructureHull beginAnchor(@PathVariable String structureId, @RequestBody AnchorRequest request) {
        return structures.beginAnchor(
                structureId,
                request.systemId(),
                request.security(),
                commandId(request.commandId())
        );
    }

    @PostMapping("/{structureId}/online")
    StructureHull finishAnchor(@PathVariable String structureId, @RequestBody CommandOnlyRequest request) {
        return structures.finishAnchor(structureId, commandId(request.commandId()));
    }

    @GetMapping("/{structureId}")
    StructureHull get(@PathVariable String structureId) {
        return structures.require(structureId);
    }

    @PostMapping("/demo/anchor")
    Map<String, Object> demoAnchor(@RequestBody(required = false) DemoRequest request) {
        String owner = request == null || request.ownerId() == null ? "local-pilot" : request.ownerId();
        String prefix = request == null || request.commandId() == null
                ? UUID.randomUUID().toString()
                : request.commandId();
        StructureClass structureClass = request == null || request.structureClass() == null
                ? StructureClass.STANDARD
                : request.structureClass();

        StructureHull packaged = structures.packageHull(owner, structureClass, prefix + "-package");
        structures.beginAnchor(packaged.structureId(), "sys-border-01", 0.2, prefix + "-anchor");
        StructureHull online = structures.finishAnchor(packaged.structureId(), prefix + "-online");
        return Map.of(
                "structureId", online.structureId(),
                "status", online.status().name(),
                "systemId", online.systemId(),
                "services", online.enabledServices()
        );
    }

    @ExceptionHandler(StructureRejectedException.class)
    ProblemDetail rejected(StructureRejectedException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        detail.setProperty("code", ex.code());
        return detail;
    }

    private static String commandId(String provided) {
        return provided == null || provided.isBlank() ? UUID.randomUUID().toString() : provided;
    }

    record PackageRequest(String ownerId, StructureClass structureClass, String commandId) {
    }

    record AnchorRequest(String systemId, double security, String commandId) {
    }

    record CommandOnlyRequest(String commandId) {
    }

    record DemoRequest(String ownerId, String commandId, StructureClass structureClass) {
    }
}
