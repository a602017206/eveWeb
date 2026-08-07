package com.starsea.structure.service;

import com.starsea.structure.hull.StructureAnchorService;
import com.starsea.structure.hull.StructureHull;
import com.starsea.structure.hull.StructureServiceType;
import com.starsea.structure.hull.StructureStatus;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 服务模块安装与依赖结算；服务被毁不删除本体。
 */
public class ServiceModuleService {
    private final StructureAnchorService anchors;
    private final Map<String, InstalledService> byInstance = new ConcurrentHashMap<>();
    private final Map<String, InstalledService> byCommand = new ConcurrentHashMap<>();

    public ServiceModuleService(StructureAnchorService anchors) {
        this.anchors = anchors;
    }

    public InstalledService install(String structureId, StructureServiceType type, String commandId) {
        InstalledService cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        StructureHull hull = anchors.require(structureId);
        if (hull.status() != StructureStatus.ONLINE && hull.status() != StructureStatus.FITTING
                && hull.status() != StructureStatus.LOW_FUEL && hull.status() != StructureStatus.DEGRADED) {
            throw new ServiceRejectedException("BAD_STATUS", "Cannot install on " + hull.status());
        }
        if (!hull.enabledServices().contains(type)) {
            throw new ServiceRejectedException("SERVICE_DENIED", "Service not enabled for hull class");
        }
        long usedSlots = listForStructure(structureId).stream()
                .filter(s -> s.status() != ServiceRuntimeStatus.DESTROYED)
                .count();
        // 槽位粗校验：以 enabledServices 数量为上限
        if (usedSlots >= hull.enabledServices().size()) {
            throw new ServiceRejectedException("NO_SLOT", "No free service slot");
        }

        String instanceId = "svc-" + UUID.randomUUID();
        ServiceRuntimeStatus status = dependenciesMet(structureId, type)
                ? ServiceRuntimeStatus.ACTIVE
                : ServiceRuntimeStatus.PAUSED_DEPENDENCY;
        InstalledService installed = new InstalledService(
                instanceId,
                structureId,
                type,
                status,
                fuelPriority(type),
                powerDraw(type),
                bandwidthDraw(type)
        );
        byInstance.put(instanceId, installed);
        byCommand.put(commandId, installed);
        reevaluate(structureId);
        return byInstance.get(instanceId);
    }

    public InstalledService destroyService(String instanceId, String commandId) {
        InstalledService cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        InstalledService current = require(instanceId);
        InstalledService destroyed = current.withStatus(ServiceRuntimeStatus.DESTROYED);
        byInstance.put(instanceId, destroyed);
        byCommand.put(commandId, destroyed);
        reevaluate(current.structureId());
        return destroyed;
    }

    public void pauseForReinforcement(String structureId) {
        for (InstalledService service : listForStructure(structureId)) {
            if (service.status() == ServiceRuntimeStatus.DESTROYED) {
                continue;
            }
            if (isEssentialDuringShield(service.serviceType())) {
                continue;
            }
            byInstance.put(service.instanceId(), service.withStatus(ServiceRuntimeStatus.PAUSED_REINFORCEMENT));
        }
    }

    public void pauseForFuel(String structureId, Set<String> instanceIdsToPause) {
        for (String instanceId : instanceIdsToPause) {
            InstalledService service = byInstance.get(instanceId);
            if (service == null || service.status() == ServiceRuntimeStatus.DESTROYED) {
                continue;
            }
            byInstance.put(instanceId, service.withStatus(ServiceRuntimeStatus.PAUSED_FUEL));
        }
    }

    public void reevaluate(String structureId) {
        for (InstalledService service : listForStructure(structureId)) {
            if (service.status() == ServiceRuntimeStatus.DESTROYED
                    || service.status() == ServiceRuntimeStatus.PAUSED_REINFORCEMENT
                    || service.status() == ServiceRuntimeStatus.PAUSED_FUEL
                    || service.status() == ServiceRuntimeStatus.DAMAGED) {
                continue;
            }
            ServiceRuntimeStatus next = dependenciesMet(structureId, service.serviceType())
                    ? ServiceRuntimeStatus.ACTIVE
                    : ServiceRuntimeStatus.PAUSED_DEPENDENCY;
            byInstance.put(service.instanceId(), service.withStatus(next));
        }
    }

    public boolean isProviding(String instanceId) {
        InstalledService service = require(instanceId);
        return service.status() == ServiceRuntimeStatus.ACTIVE;
    }

    public boolean hasActive(String structureId, StructureServiceType type) {
        return listForStructure(structureId).stream()
                .anyMatch(s -> s.serviceType() == type && s.status() == ServiceRuntimeStatus.ACTIVE);
    }

    public InstalledService require(String instanceId) {
        InstalledService service = byInstance.get(instanceId);
        if (service == null) {
            throw new ServiceRejectedException("NO_SERVICE", "Service instance not found");
        }
        return service;
    }

    public List<InstalledService> listForStructure(String structureId) {
        List<InstalledService> result = new ArrayList<>();
        for (InstalledService service : byInstance.values()) {
            if (service.structureId().equals(structureId)) {
                result.add(service);
            }
        }
        result.sort(Comparator.comparing(InstalledService::instanceId));
        return List.copyOf(result);
    }

    public List<InstalledService> activeByFuelPriorityAscending(String structureId) {
        return listForStructure(structureId).stream()
                .filter(s -> s.status() == ServiceRuntimeStatus.ACTIVE)
                .sorted(Comparator.comparingInt(InstalledService::fuelPriority))
                .toList();
    }

    private boolean dependenciesMet(String structureId, StructureServiceType type) {
        return switch (type) {
            case SHIPYARD -> hasActive(structureId, StructureServiceType.COMPONENT)
                    && hasActive(structureId, StructureServiceType.WAREHOUSE);
            case ASSEMBLY, REFINERY, COMPONENT, MINING_DISPATCH ->
                    hasActive(structureId, StructureServiceType.WAREHOUSE)
                            || type == StructureServiceType.WAREHOUSE;
            default -> true;
        };
    }

    private static boolean isEssentialDuringShield(StructureServiceType type) {
        return type == StructureServiceType.DOCKING
                || type == StructureServiceType.WAREHOUSE
                || type == StructureServiceType.BASIC_SENTRY;
    }

    /** 数值越小越先因燃料不足被暂停（制造优先下线）。 */
    static int fuelPriority(StructureServiceType type) {
        return switch (type) {
            case ASSEMBLY, REFINERY, COMPONENT, SHIPYARD, MINING_DISPATCH -> 10;
            case BASIC_SENTRY -> 40;
            case DOCKING -> 60;
            case WAREHOUSE -> 80;
            case MARKET -> 5;
        };
    }

    private static int powerDraw(StructureServiceType type) {
        return switch (type) {
            case SHIPYARD -> 40;
            case ASSEMBLY, REFINERY -> 25;
            case COMPONENT, MINING_DISPATCH -> 20;
            case BASIC_SENTRY -> 30;
            case DOCKING, WAREHOUSE -> 10;
            case MARKET -> 15;
        };
    }

    private static int bandwidthDraw(StructureServiceType type) {
        return type == StructureServiceType.BASIC_SENTRY ? 5 : 0;
    }
}
