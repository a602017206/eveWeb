package com.starsea.combat;

import com.starsea.ship.DefenseProfile;
import java.util.List;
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
@RequestMapping("/api/v1/combat")
class CombatController {
    private final CombatResolutionService combatResolutionService;

    CombatController(CombatResolutionService combatResolutionService) {
        this.combatResolutionService = combatResolutionService;
    }

    @PostMapping("/resolve")
    CombatResult resolve(@RequestBody ResolveRequest request) {
        String commandId = request.commandId() == null || request.commandId().isBlank()
                ? UUID.randomUUID().toString()
                : request.commandId();
        CombatCommand command = new CombatCommand(
                commandId,
                request.seed() == null ? 1L : request.seed(),
                toCombatant(request.attacker()),
                toCombatant(request.defender()),
                request.range() == null ? CombatRange.MEDIUM : request.range(),
                request.intent() == null ? CombatIntent.SUPPRESS : request.intent(),
                request.attackerModules() == null ? List.of() : request.attackerModules(),
                request.defenderModules() == null ? List.of() : request.defenderModules()
        );
        return combatResolutionService.resolve(command);
    }

    @PostMapping("/demo")
    CombatResult demo(@RequestBody(required = false) DemoRequest request) {
        String commandId = request == null || request.commandId() == null || request.commandId().isBlank()
                ? UUID.randomUUID().toString()
                : request.commandId();
        long seed = request == null || request.seed() == null ? 42L : request.seed();
        Combatant attacker = demoPilot("pilot-local", 200, 800);
        Combatant defender = demoPilot("npc-raider", 120, 600);
        defender = new Combatant(
                defender.id(),
                defender.hullId(),
                defender.capacitor(),
                defender.capacitorMax(),
                defender.heat(),
                defender.evacuateProgress(),
                40,
                30,
                20,
                defender.defenseProfile(),
                defender.insuranceBaseline(),
                List.of("mod-beam-t1", "ore-common")
        );
        return combatResolutionService.resolve(new CombatCommand(
                commandId,
                seed,
                attacker,
                defender,
                CombatRange.CLOSE,
                CombatIntent.SUPPRESS,
                List.of(new CombatModule("mod-beam-t1", ModuleRole.WEAPON, DamageType.THERMAL, 80, 20, true)),
                List.of()
        ));
    }

    @GetMapping("/loot-grants/{commandId}")
    Map<String, Object> lootGrants(@PathVariable String commandId) {
        return Map.of(
                "commandId", commandId,
                "grants", combatResolutionService.lootGrantsFor(commandId)
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        detail.setProperty("code", "COMBAT_REJECTED");
        return detail;
    }

    private static Combatant toCombatant(CombatantDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("combatant required");
        }
        DefenseProfile profile = dto.defenseProfile() == null
                ? new DefenseProfile(dto.shieldHp(), dto.armorHp(), dto.structureHp(), 0.2, 0.2, 0.2, 0.2)
                : dto.defenseProfile();
        return new Combatant(
                dto.id(),
                dto.hullId() == null ? "hull-frigate-yaohuan-01" : dto.hullId(),
                dto.capacitor(),
                dto.capacitorMax() <= 0 ? dto.capacitor() : dto.capacitorMax(),
                dto.heat(),
                dto.evacuateProgress(),
                dto.shieldHp(),
                dto.armorHp(),
                dto.structureHp(),
                profile,
                dto.insuranceBaseline(),
                dto.cargoItemIds() == null ? List.of() : dto.cargoItemIds()
        );
    }

    private static Combatant demoPilot(String id, long capacitor, long insurance) {
        return new Combatant(
                id,
                "hull-frigate-yaohuan-01",
                capacitor,
                capacitor,
                0,
                0,
                120,
                100,
                80,
                new DefenseProfile(120, 100, 80, 0.2, 0.2, 0.2, 0.2),
                insurance,
                List.of()
        );
    }

    record ResolveRequest(
            String commandId,
            Long seed,
            CombatantDto attacker,
            CombatantDto defender,
            CombatRange range,
            CombatIntent intent,
            List<CombatModule> attackerModules,
            List<CombatModule> defenderModules
    ) {
    }

    record CombatantDto(
            String id,
            String hullId,
            long capacitor,
            long capacitorMax,
            int heat,
            int evacuateProgress,
            long shieldHp,
            long armorHp,
            long structureHp,
            DefenseProfile defenseProfile,
            long insuranceBaseline,
            List<String> cargoItemIds
    ) {
    }

    record DemoRequest(String commandId, Long seed) {
    }
}
