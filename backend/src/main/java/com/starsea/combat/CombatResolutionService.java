package com.starsea.combat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单回合（6 秒）文字战斗结算权威。
 * 顺序：锁定/距离 → 电容与模块 → 干扰 → 防御 → 攻击 → 热量。
 */
public class CombatResolutionService {
    private final CombatLogFormatter formatter = new CombatLogFormatter();
    private final Map<String, CombatResult> resolvedByCommand = new ConcurrentHashMap<>();
    private final Map<String, Integer> lootGrantCount = new ConcurrentHashMap<>();

    public CombatResult resolve(CombatCommand command) {
        CombatResult cached = resolvedByCommand.get(command.commandId());
        if (cached != null) {
            return cached;
        }

        MutableCombatant attacker = MutableCombatant.from(command.attacker());
        MutableCombatant defender = MutableCombatant.from(command.defender());
        List<CombatLogEvent> events = new ArrayList<>();
        Set<String> activated = new LinkedHashSet<>();

        events.add(new CombatLogEvent(
                "LOCK",
                null,
                "RANGE",
                0,
                "NONE",
                "range=" + command.range().name() + " intent=" + command.intent().name()
        ));

        activateSide("ATTACKER", command.attackerModules(), attacker, defender, events, activated);
        activateSide("DEFENDER", command.defenderModules(), defender, attacker, events, activated);

        events.add(new CombatLogEvent("DEFENSE", null, "PASSIVE", 0, "NONE", "passive resists applied on hit"));

        fireWeapons("ATTACKER", command.attackerModules(), attacker, defender, events, activated);
        fireWeapons("DEFENDER", command.defenderModules(), defender, attacker, events, activated);

        applyHeat(attacker, command.attackerModules(), events);
        applyHeat(defender, command.defenderModules(), events);

        List<String> loot = List.of();
        long insurance = 0L;
        boolean destroyed = defender.structureHp <= 0;
        if (destroyed) {
            loot = List.copyOf(command.defender().cargoItemIds());
            insurance = Math.max(0L, command.defender().insuranceBaseline());
            events.add(new CombatLogEvent(
                    "LOSS",
                    null,
                    "DESTROYED",
                    insurance,
                    "STRUCTURE",
                    "wreck loot=" + loot.size() + " insurance=" + insurance
            ));
            lootGrantCount.merge(command.commandId(), 1, Integer::sum);
        }

        CombatResult result = new CombatResult(
                command.commandId(),
                attacker.snapshot(),
                defender.snapshot(),
                formatter.format(events),
                List.copyOf(activated),
                loot,
                insurance,
                destroyed,
                List.copyOf(events)
        );
        resolvedByCommand.put(command.commandId(), result);
        return result;
    }

    public int lootGrantsFor(String commandId) {
        return lootGrantCount.getOrDefault(commandId, 0);
    }

    private void activateSide(
            String side,
            List<CombatModule> modules,
            MutableCombatant actor,
            MutableCombatant foe,
            List<CombatLogEvent> events,
            Set<String> activated
    ) {
        for (CombatModule module : modules) {
            if (!module.active() || module.role() == ModuleRole.WEAPON) {
                continue;
            }
            if (!consumeCapacitor(actor, module, events)) {
                continue;
            }
            activated.add(module.moduleId());
            if (module.role() == ModuleRole.TACKLE) {
                foe.evacuateProgress = 0;
                events.add(new CombatLogEvent(
                        "EWAR",
                        module.moduleId(),
                        "EVACUATE_RESET",
                        0,
                        "NONE",
                        side + " tackle cleared evacuate"
                ));
            } else {
                events.add(new CombatLogEvent(
                        "MODULE",
                        module.moduleId(),
                        module.role().name(),
                        module.capacitorCost(),
                        "NONE",
                        side + " module online"
                ));
            }
        }
    }

    private void fireWeapons(
            String side,
            List<CombatModule> modules,
            MutableCombatant actor,
            MutableCombatant foe,
            List<CombatLogEvent> events,
            Set<String> activated
    ) {
        for (CombatModule module : modules) {
            if (!module.active() || module.role() != ModuleRole.WEAPON) {
                continue;
            }
            if (!consumeCapacitor(actor, module, events)) {
                continue;
            }
            activated.add(module.moduleId());
            applyDamage(side, module, foe, events);
        }
    }

    private boolean consumeCapacitor(MutableCombatant actor, CombatModule module, List<CombatLogEvent> events) {
        if (actor.capacitor < module.capacitorCost()) {
            events.add(new CombatLogEvent(
                    "MODULE_BLOCK",
                    module.moduleId(),
                    "NO_CAPACITOR",
                    module.capacitorCost(),
                    "NONE",
                    "capacitor too low"
            ));
            return false;
        }
        actor.capacitor -= module.capacitorCost();
        return true;
    }

    private void applyDamage(
            String side,
            CombatModule module,
            MutableCombatant target,
            List<CombatLogEvent> events
    ) {
        double resist = resistFor(target, module.damageType());
        long raw = module.damage();
        long effective = Math.max(0L, Math.round(raw * (1.0 - resist)));
        long remaining = effective;
        List<String> layersHit = new ArrayList<>();

        if (remaining > 0 && target.shieldHp > 0) {
            long absorbed = Math.min(target.shieldHp, remaining);
            target.shieldHp -= absorbed;
            remaining -= absorbed;
            layersHit.add("SHIELD");
            events.add(new CombatLogEvent(
                    "ATTACK",
                    module.moduleId(),
                    module.damageType().name(),
                    absorbed,
                    "SHIELD",
                    side + " resisted=" + String.format(Locale.ROOT, "%.2f", resist)
            ));
        }
        if (remaining > 0 && target.armorHp > 0) {
            long absorbed = Math.min(target.armorHp, remaining);
            target.armorHp -= absorbed;
            remaining -= absorbed;
            layersHit.add("ARMOR");
            events.add(new CombatLogEvent(
                    "ATTACK",
                    module.moduleId(),
                    module.damageType().name(),
                    absorbed,
                    "ARMOR",
                    side + " overflow to armor"
            ));
        }
        if (remaining > 0 && target.structureHp > 0) {
            long absorbed = Math.min(target.structureHp, remaining);
            target.structureHp -= absorbed;
            layersHit.add("STRUCTURE");
            events.add(new CombatLogEvent(
                    "ATTACK",
                    module.moduleId(),
                    module.damageType().name(),
                    absorbed,
                    "STRUCTURE",
                    side + " overflow to structure"
            ));
        }

        if (layersHit.size() > 1) {
            events.add(new CombatLogEvent(
                    "ATTACK",
                    module.moduleId(),
                    "LAYER_CROSS",
                    effective,
                    String.join("+", layersHit),
                    "crossed " + String.join(" then ", layersHit)
            ));
        }
    }

    private void applyHeat(MutableCombatant actor, List<CombatModule> modules, List<CombatLogEvent> events) {
        long activeCount = modules.stream().filter(CombatModule::active).count();
        if (activeCount == 0) {
            return;
        }
        int gain = (int) Math.min(100, activeCount * 5);
        actor.heat = Math.min(100, actor.heat + gain);
        events.add(new CombatLogEvent(
                "HEAT",
                null,
                "HEAT_GAIN",
                gain,
                "NONE",
                "heat=" + actor.heat
        ));
    }

    private static double resistFor(MutableCombatant target, DamageType type) {
        return switch (type) {
            case EM -> target.emResist;
            case THERMAL -> target.thermalResist;
            case KINETIC -> target.kineticResist;
            case EXPLOSIVE -> target.explosiveResist;
        };
    }

    private static final class MutableCombatant {
        final String id;
        long capacitor;
        final long capacitorMax;
        int heat;
        int evacuateProgress;
        long shieldHp;
        long armorHp;
        long structureHp;
        final double emResist;
        final double thermalResist;
        final double kineticResist;
        final double explosiveResist;

        private MutableCombatant(
                String id,
                long capacitor,
                long capacitorMax,
                int heat,
                int evacuateProgress,
                long shieldHp,
                long armorHp,
                long structureHp,
                double emResist,
                double thermalResist,
                double kineticResist,
                double explosiveResist
        ) {
            this.id = id;
            this.capacitor = capacitor;
            this.capacitorMax = capacitorMax;
            this.heat = heat;
            this.evacuateProgress = evacuateProgress;
            this.shieldHp = shieldHp;
            this.armorHp = armorHp;
            this.structureHp = structureHp;
            this.emResist = emResist;
            this.thermalResist = thermalResist;
            this.kineticResist = kineticResist;
            this.explosiveResist = explosiveResist;
        }

        static MutableCombatant from(Combatant source) {
            return new MutableCombatant(
                    source.id(),
                    source.capacitor(),
                    source.capacitorMax(),
                    source.heat(),
                    source.evacuateProgress(),
                    source.shieldHp(),
                    source.armorHp(),
                    source.structureHp(),
                    source.defenseProfile().emResist(),
                    source.defenseProfile().thermalResist(),
                    source.defenseProfile().kineticResist(),
                    source.defenseProfile().explosiveResist()
            );
        }

        CombatantSnapshot snapshot() {
            return new CombatantSnapshot(id, capacitor, heat, evacuateProgress, shieldHp, armorHp, structureHp);
        }
    }
}
