package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.SystemDefinition;
import com.starsea.universe.UnknownSystemException;
import java.util.concurrent.ThreadLocalRandom;

public class CrimeResponseService {
    private final InMemoryUniverseCatalog catalog;

    public CrimeResponseService(InMemoryUniverseCatalog catalog) {
        this.catalog = catalog;
    }

    public CrimeEvent report(String systemId, String action, String actorPilotId) {
        SystemDefinition system;
        try {
            system = catalog.requireSystem(systemId);
        } catch (UnknownSystemException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        double security = system.security();
        if (security >= 0.8) {
            return new CrimeEvent(systemId, action, actorPilotId, "POLICE", randomBetween(4, 10));
        }
        if (security >= 0.5) {
            return new CrimeEvent(systemId, action, actorPilotId, "POLICE", randomBetween(10, 25));
        }
        if (security >= 0.1) {
            return new CrimeEvent(systemId, action, actorPilotId, "PATROL", randomBetween(30, 90));
        }
        return new CrimeEvent(systemId, action, actorPilotId, "NONE", 0);
    }

    private static int randomBetween(int minInclusive, int maxInclusive) {
        return ThreadLocalRandom.current().nextInt(minInclusive, maxInclusive + 1);
    }
}
