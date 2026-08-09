package com.starsea.sovereignty;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 00/远域主权：勘测→占领；维护不足有序停机；转移不铸造免费资产。
 */
public class SovereigntyClaimService {
    private final Map<String, SystemSovereigntyProfile> catalog;
    private final Map<String, Set<String>> surveys = new ConcurrentHashMap<>();
    private final Map<String, SovereigntyClaim> claimsBySystem = new ConcurrentHashMap<>();
    private final Map<String, SovereigntyClaim> claimsByCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> maintenance = new ConcurrentHashMap<>();
    private final Map<String, MaintenancePhase> phases = new ConcurrentHashMap<>();
    private final Map<String, TransferResult> transfersByCommand = new ConcurrentHashMap<>();

    public SovereigntyClaimService(Map<String, SystemSovereigntyProfile> catalog) {
        this.catalog = Map.copyOf(catalog);
    }

    public void completeSurvey(String fleetId, String systemId, String commandId) {
        requireEligible(systemId);
        surveys.computeIfAbsent(systemId, ignored -> ConcurrentHashMap.newKeySet()).add(fleetId);
    }

    public SovereigntyClaim claim(String fleetId, String systemId, String commandId) {
        SovereigntyClaim cached = claimsByCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        SystemSovereigntyProfile profile = requireProfile(systemId);
        if (systemId.startsWith("wh-") || "WORMHOLE".equals(profile.regionTier())) {
            throw new SovereigntyRejectedException("SOVEREIGNTY_DENIED", "Wormhole systems deny sovereignty");
        }
        if (!profile.sovereigntyEligible()) {
            throw new SovereigntyRejectedException("REGION_DENIED", "System not sovereignty eligible");
        }
        if (!surveys.getOrDefault(systemId, Set.of()).contains(fleetId)) {
            throw new SovereigntyRejectedException("SURVEY_REQUIRED", "Survey control cycle incomplete");
        }
        if (claimsBySystem.containsKey(systemId)) {
            throw new SovereigntyRejectedException("ALREADY_CLAIMED", "System already claimed");
        }
        SovereigntyClaim claim = new SovereigntyClaim(
                "sov-" + UUID.randomUUID(),
                systemId,
                fleetId,
                SovereigntyClaimStatus.HELD,
                false,
                commandId
        );
        claimsBySystem.put(systemId, claim);
        claimsByCommand.put(commandId, claim);
        maintenance.put(systemId, new AtomicInteger(0));
        phases.put(systemId, MaintenancePhase.HEALTHY);
        return claim;
    }

    public void depositMaintenance(String systemId, int units, String commandId) {
        require(systemId);
        maintenance.computeIfAbsent(systemId, ignored -> new AtomicInteger()).addAndGet(units);
    }

    public MaintenanceTickResult tickMaintenance(String systemId, int consume) {
        SovereigntyClaim claim = require(systemId);
        AtomicInteger pool = maintenance.computeIfAbsent(systemId, ignored -> new AtomicInteger());
        int remaining = pool.addAndGet(-consume);
        if (remaining < 0) {
            pool.set(0);
            remaining = 0;
        }
        MaintenancePhase current = phases.getOrDefault(systemId, MaintenancePhase.HEALTHY);
        MaintenancePhase next = current;
        // 维护缓冲不足（<2）时按税/市场 → 工业/资源 → 可争夺 递进停机，且不发放免费资产
        if (remaining < 2) {
            next = switch (current) {
                case HEALTHY -> MaintenancePhase.TAX_MARKET_OFF;
                case TAX_MARKET_OFF -> MaintenancePhase.INDUSTRY_RESOURCE_OFF;
                case INDUSTRY_RESOURCE_OFF, CONTESTABLE -> MaintenancePhase.CONTESTABLE;
            };
            phases.put(systemId, next);
            if (next == MaintenancePhase.CONTESTABLE) {
                claimsBySystem.put(systemId, new SovereigntyClaim(
                        claim.claimId(),
                        claim.systemId(),
                        claim.fleetId(),
                        SovereigntyClaimStatus.CONTESTABLE,
                        true,
                        claim.commandId()
                ));
            }
        }
        return new MaintenanceTickResult(systemId, next, 0, 0, Math.max(0, remaining));
    }

    public TransferResult recordTransfer(String structureId, String systemId, String newOwnerFleetId, String commandId) {
        TransferResult cached = transfersByCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        // 主权转移只换经营权，绝不铸造 ISK/物品
        TransferResult result = new TransferResult(structureId, systemId, newOwnerFleetId, 0, 0, commandId);
        transfersByCommand.put(commandId, result);
        return result;
    }

    public SovereigntyClaim require(String systemId) {
        SovereigntyClaim claim = claimsBySystem.get(systemId);
        if (claim == null) {
            throw new SovereigntyRejectedException("NO_CLAIM", "No claim for " + systemId);
        }
        return claim;
    }

    public int claimCountForSystem(String systemId) {
        return claimsBySystem.containsKey(systemId) ? 1 : 0;
    }

    private SystemSovereigntyProfile requireEligible(String systemId) {
        SystemSovereigntyProfile profile = requireProfile(systemId);
        if (!profile.sovereigntyEligible()) {
            if (systemId.startsWith("wh-") || "WORMHOLE".equals(profile.regionTier())) {
                throw new SovereigntyRejectedException("SOVEREIGNTY_DENIED", "Wormhole systems deny sovereignty");
            }
            throw new SovereigntyRejectedException("REGION_DENIED", "System not sovereignty eligible");
        }
        return profile;
    }

    private SystemSovereigntyProfile requireProfile(String systemId) {
        SystemSovereigntyProfile profile = catalog.get(systemId);
        if (profile == null) {
            if (systemId.startsWith("wh-")) {
                return new SystemSovereigntyProfile(systemId, "WORMHOLE", false);
            }
            throw new SovereigntyRejectedException("UNKNOWN_SYSTEM", "Unknown system " + systemId);
        }
        return profile;
    }
}
