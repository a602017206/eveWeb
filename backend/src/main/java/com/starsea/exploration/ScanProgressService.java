package com.starsea.exploration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 探针渐进扫描：≥25% 揭示类型，100% 解锁跃迁坐标；探索舰船体加成。
 */
public class ScanProgressService {
    private final Map<String, Signature> signatures = new ConcurrentHashMap<>();
    private final Map<String, ScanResult> progress = new ConcurrentHashMap<>();
    private final Map<String, ScanResult> byCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> commandCounts = new ConcurrentHashMap<>();

    public void seedSignature(Signature signature) {
        signatures.put(signature.signatureId(), signature);
    }

    public ScanResult scan(
            String pilotId,
            String signatureId,
            int probeStrength,
            String hullTypeId,
            String commandId
    ) {
        ScanResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        Signature signature = signatures.get(signatureId);
        if (signature == null) {
            throw new ExplorationRejectedException("UNKNOWN_SIGNATURE", "Unknown signature");
        }

        String key = pilotId + "|" + signatureId;
        ScanResult current = progress.getOrDefault(
                key,
                new ScanResult(signatureId, pilotId, 0, SignatureType.UNKNOWN, null, null)
        );

        int gain = Math.max(1, (int) Math.round(probeStrength * hullEfficiency(hullTypeId)));
        int next = Math.min(100, current.progressPercent() + gain);
        SignatureType revealed = next >= 25 ? signature.type() : SignatureType.UNKNOWN;
        String warp = next >= 100 ? signature.warpCoordinateString() : null;

        ScanResult result = new ScanResult(signatureId, pilotId, next, revealed, warp, commandId);
        progress.put(key, result);
        byCommand.put(commandId, result);
        commandCounts.computeIfAbsent(commandId, ignored -> new AtomicInteger()).incrementAndGet();
        return result;
    }

    public String warpCoordinatesFor(String pilotId, String signatureId) {
        ScanResult result = progress.get(pilotId + "|" + signatureId);
        if (result == null || result.progressPercent() < 100 || result.warpCoordinates() == null) {
            throw new ExplorationRejectedException("NOT_SCANNED", "Pilot has not fully scanned this signature");
        }
        return result.warpCoordinates();
    }

    public ScanResult requireFullScan(String pilotId, String signatureId) {
        ScanResult result = progress.get(pilotId + "|" + signatureId);
        if (result == null || result.progressPercent() < 100 || result.warpCoordinates() == null) {
            throw new ExplorationRejectedException("NOT_SCANNED", "Pilot has not fully scanned this signature");
        }
        return result;
    }

    public int scanCountForCommand(String commandId) {
        AtomicInteger count = commandCounts.get(commandId);
        return count == null ? 0 : count.get();
    }

    /**
     * 护卫基线效率 0.5；探索舰 5/6，使 probe=30 时首扫恰好达到类型揭示阈值 25%。
     */
    private static double hullEfficiency(String hullTypeId) {
        if (hullTypeId != null && hullTypeId.startsWith("hull-explorer-")) {
            return 5.0 / 6.0;
        }
        return 0.5;
    }
}
