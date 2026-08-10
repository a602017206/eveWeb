package com.starsea.exploration.wormhole;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 虫洞入口刷新：维持 18–30 活跃入口、多出口与洞套洞；坍塌不删建筑；未发现不泄露目的地。
 */
public class WormholeRefreshService {
    private final Map<String, WormholeSystem> systems;
    private final Map<String, WormholeEntrance> entrances = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> discoveries = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> structuresBySystem = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> remainingMass = new ConcurrentHashMap<>();

    public WormholeRefreshService(Map<String, WormholeSystem> systems) {
        this.systems = Map.copyOf(systems);
    }

    public void refresh(Instant now, long seed) {
        entrances.clear();
        remainingMass.clear();
        Random random = new Random(seed);
        int target = 18 + random.nextInt(13); // 18..30
        List<String> wormholeIds = new ArrayList<>(systems.keySet());
        List<String> known = new ArrayList<>(WormholeCatalog.knownAnchorSystems());

        // 保证每个虫洞至少 2 个入口（多出口）
        for (String wh : wormholeIds) {
            String fromA = known.get(random.nextInt(known.size()));
            putEntrance("wh-e-" + wh + "-a", fromA, wh, now, random);
            String fromB = known.get(random.nextInt(known.size()));
            putEntrance("wh-e-" + wh + "-b", fromB, wh, now, random);
        }

        // 至少一条洞套洞
        putEntrance(
                "wh-e-nested-01",
                "wh-shallow-01",
                "wh-mid-01",
                now,
                random
        );

        int created = entrances.size();
        int index = 0;
        while (created < target) {
            String from = random.nextBoolean()
                    ? known.get(random.nextInt(known.size()))
                    : wormholeIds.get(random.nextInt(wormholeIds.size()));
            String to = wormholeIds.get(random.nextInt(wormholeIds.size()));
            if (from.equals(to)) {
                continue;
            }
            putEntrance("wh-e-extra-" + index++, from, to, now, random);
            created = entrances.size();
            if (index > 200) {
                break;
            }
        }

        // 若超过 30，裁剪 extras（保留系统多出口与 nested）
        if (entrances.size() > 30) {
            List<String> extras = entrances.keySet().stream()
                    .filter(id -> id.startsWith("wh-e-extra-"))
                    .sorted()
                    .toList();
            for (String id : extras) {
                if (entrances.size() <= 30) {
                    break;
                }
                entrances.remove(id);
                remainingMass.remove(id);
            }
        }
    }

    public int activeEntranceCount(Instant now) {
        return (int) entrances.values().stream().filter(e -> isLive(e, now)).count();
    }

    public int wormholeSystemCount() {
        return systems.size();
    }

    public Set<String> wormholeSystemIds() {
        return Set.copyOf(systems.keySet());
    }

    public List<WormholeEntrance> listActiveEntrances(Instant now) {
        return entrances.values().stream().filter(e -> isLive(e, now)).toList();
    }

    public List<WormholeEntrance> entrancesForSystem(String systemId, Instant now) {
        return listActiveEntrances(now).stream()
                .filter(e -> e.toSystemId().equals(systemId) || e.fromSystemId().equals(systemId))
                .toList();
    }

    public void collapse(String entranceId, Instant now) {
        WormholeEntrance entrance = require(entranceId);
        WormholeEntrance collapsed = new WormholeEntrance(
                entrance.entranceId(),
                entrance.fromSystemId(),
                entrance.toSystemId(),
                entrance.massBudget(),
                0L,
                entrance.singleTransitMassCap(),
                now,
                true
        );
        entrances.put(entranceId, collapsed);
        remainingMass.put(entranceId, new AtomicLong(0));
    }

    public boolean isActive(String entranceId, Instant now) {
        WormholeEntrance entrance = entrances.get(entranceId);
        return entrance != null && isLive(entrance, now);
    }

    public boolean isCollapsed(String entranceId) {
        WormholeEntrance entrance = entrances.get(entranceId);
        return entrance != null && entrance.collapsed();
    }

    public void recordAnchoredStructure(String systemId, String structureId) {
        structuresBySystem.computeIfAbsent(systemId, ignored -> ConcurrentHashMap.newKeySet()).add(structureId);
    }

    public Set<String> anchoredStructures(String systemId) {
        return Set.copyOf(structuresBySystem.getOrDefault(systemId, Set.of()));
    }

    public void discover(String pilotId, String entranceId, String commandId) {
        require(entranceId);
        discoveries.computeIfAbsent(entranceId, ignored -> ConcurrentHashMap.newKeySet()).add(pilotId);
    }

    public WormholeEntranceView viewForPilot(String pilotId, String entranceId, Instant now) {
        WormholeEntrance entrance = require(entranceId);
        if (!isLive(entrance, now)) {
            throw new WormholeRejectedException("COLLAPSED", "Entrance collapsed");
        }
        if (!discoveredBy(pilotId, entranceId)) {
            throw new WormholeRejectedException("NOT_DISCOVERED", "Entrance not discovered by pilot");
        }
        return new WormholeEntranceView(
                entrance.entranceId(),
                entrance.fromSystemId(),
                entrance.toSystemId(),
                remainingMass(entranceId),
                entrance.singleTransitMassCap(),
                entrance.expiresAt(),
                true
        );
    }

    public List<WormholeEntranceView> publicIndex(String pilotId, Instant now) {
        List<WormholeEntranceView> views = new ArrayList<>();
        for (WormholeEntrance entrance : listActiveEntrances(now)) {
            boolean known = discoveredBy(pilotId, entrance.entranceId());
            views.add(new WormholeEntranceView(
                    entrance.entranceId(),
                    known ? entrance.fromSystemId() : "",
                    known ? entrance.toSystemId() : "",
                    known ? remainingMass(entrance.entranceId()) : -1L,
                    entrance.singleTransitMassCap(),
                    entrance.expiresAt(),
                    known
            ));
        }
        return views;
    }

    public void assertSovereigntyAllowed(String systemId) {
        WormholeSystem system = systems.get(systemId);
        if (system != null && !system.sovereigntyEligible()) {
            throw new WormholeRejectedException("SOVEREIGNTY_DENIED", "Wormhole systems deny sovereignty");
        }
    }

    public void setRemainingMass(String entranceId, long mass) {
        require(entranceId);
        remainingMass.put(entranceId, new AtomicLong(mass));
        WormholeEntrance entrance = entrances.get(entranceId);
        entrances.put(entranceId, new WormholeEntrance(
                entrance.entranceId(),
                entrance.fromSystemId(),
                entrance.toSystemId(),
                Math.max(entrance.massBudget(), mass),
                mass,
                entrance.singleTransitMassCap(),
                entrance.expiresAt(),
                false
        ));
    }

    public long remainingMass(String entranceId) {
        AtomicLong value = remainingMass.get(entranceId);
        if (value == null) {
            throw new WormholeRejectedException("UNKNOWN_ENTRANCE", "Unknown entrance");
        }
        return value.get();
    }

    public boolean tryConsumeMass(String entranceId, long mass) {
        AtomicLong value = remainingMass.get(entranceId);
        if (value == null) {
            throw new WormholeRejectedException("UNKNOWN_ENTRANCE", "Unknown entrance");
        }
        while (true) {
            long current = value.get();
            if (current < mass) {
                return false;
            }
            if (value.compareAndSet(current, current - mass)) {
                if (current - mass == 0) {
                    collapse(entranceId, Instant.now());
                }
                return true;
            }
        }
    }

    public WormholeEntrance require(String entranceId) {
        WormholeEntrance entrance = entrances.get(entranceId);
        if (entrance == null) {
            throw new WormholeRejectedException("UNKNOWN_ENTRANCE", "Unknown entrance " + entranceId);
        }
        return entrance;
    }

    public boolean discoveredBy(String pilotId, String entranceId) {
        return discoveries.getOrDefault(entranceId, Set.of()).contains(pilotId);
    }

    /** 供深层洞套洞等内容层追加入口（幂等）。 */
    public void putOrReplaceEntrance(
            String id,
            String from,
            String to,
            long budget,
            long singleTransitMassCap,
            Instant expiresAt
    ) {
        WormholeEntrance entrance = new WormholeEntrance(
                id, from, to, budget, budget, singleTransitMassCap, expiresAt, false
        );
        entrances.put(id, entrance);
        remainingMass.put(id, new AtomicLong(budget));
    }

    private void putEntrance(String id, String from, String to, Instant now, Random random) {
        if (entrances.containsKey(id)) {
            return;
        }
        long budget = 8_000 + random.nextInt(12_000);
        long cap = 800 + random.nextInt(400);
        putOrReplaceEntrance(id, from, to, budget, cap, now.plusSeconds(86_400 + random.nextInt(86_400)));
    }

    private boolean isLive(WormholeEntrance entrance, Instant now) {
        if (entrance.collapsed() || now.isAfter(entrance.expiresAt())) {
            return false;
        }
        AtomicLong remaining = remainingMass.get(entrance.entranceId());
        return remaining != null && remaining.get() > 0;
    }
}
