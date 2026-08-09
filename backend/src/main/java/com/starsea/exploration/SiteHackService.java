package com.starsea.exploration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 数据/遗迹站点回合：仅完整扫描者可开罐；成功给数据核心或遗迹件。
 */
public class SiteHackService {
    private final ScanProgressService scans;
    private final Map<String, HackResult> byCommand = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> commandCounts = new ConcurrentHashMap<>();

    public SiteHackService(ScanProgressService scans) {
        this.scans = scans;
    }

    public HackResult hack(String pilotId, String signatureId, String commandId) {
        HackResult cached = byCommand.get(commandId);
        if (cached != null) {
            return cached;
        }
        ScanResult scan = scans.requireFullScan(pilotId, signatureId);
        String lootItem = scan.revealedType() == SignatureType.RELIC ? "relic-fragment" : "datacore-electronics";
        HackResult result = new HackResult(
                "hack-" + signatureId + "-" + pilotId,
                signatureId,
                pilotId,
                scan.revealedType(),
                lootItem,
                1,
                scan.warpCoordinates(),
                commandId
        );
        byCommand.put(commandId, result);
        commandCounts.computeIfAbsent(commandId, ignored -> new AtomicInteger()).incrementAndGet();
        return result;
    }

    public int hackCountForCommand(String commandId) {
        AtomicInteger count = commandCounts.get(commandId);
        return count == null ? 0 : count.get();
    }
}
