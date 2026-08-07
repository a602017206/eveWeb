package com.starsea.structure.service;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureStatus;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 燃料账本与按优先级降级；耗尽不删除本体。 */
public class FuelDegradationService {
    private final StructureAnchorService anchors;
    private final ServiceModuleService services;
    private final Map<String, Long> fuelByStructure = new ConcurrentHashMap<>();
    private final Map<String, Long> depositByCommand = new ConcurrentHashMap<>();

    public FuelDegradationService(StructureAnchorService anchors, ServiceModuleService services) {
        this.anchors = anchors;
        this.services = services;
    }

    public long depositFuel(String structureId, long amount, String commandId) {
        Long cached = depositByCommand.get(commandId);
        if (cached != null) {
            return fuelByStructure.getOrDefault(structureId, 0L);
        }
        anchors.require(structureId);
        if (amount <= 0) {
            throw new ServiceRejectedException("INVALID_FUEL", "Fuel amount must be positive");
        }
        long next = fuelByStructure.merge(structureId, amount, Long::sum);
        depositByCommand.put(commandId, amount);
        if (next > 0 && anchors.require(structureId).status() == StructureStatus.DEGRADED) {
            anchors.markStatus(structureId, StructureStatus.ONLINE);
            services.reevaluate(structureId);
        }
        return next;
    }

    public long fuelRemaining(String structureId) {
        return fuelByStructure.getOrDefault(structureId, 0L);
    }

    public List<InstalledService> tickHours(String structureId, int hours) {
        anchors.require(structureId);
        for (int hour = 0; hour < hours; hour++) {
            long fuel = fuelRemaining(structureId);
            if (fuel > 0) {
                fuelByStructure.put(structureId, fuel - 1);
                continue;
            }
            List<InstalledService> active = services.activeByFuelPriorityAscending(structureId);
            if (active.isEmpty()) {
                anchors.markStatus(structureId, StructureStatus.DEGRADED);
                break;
            }
            Set<String> pause = new HashSet<>();
            pause.add(active.getFirst().instanceId());
            services.pauseForFuel(structureId, pause);
            anchors.markStatus(structureId, StructureStatus.LOW_FUEL);
        }
        if (fuelRemaining(structureId) == 0) {
            anchors.markStatus(structureId, StructureStatus.DEGRADED);
        }
        return services.listForStructure(structureId);
    }
}
