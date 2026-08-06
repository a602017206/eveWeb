package com.starsea.navigation;

import com.starsea.universe.InMemoryUniverseCatalog;
import com.starsea.universe.TransitLinkDefinition;

public class TransitCommandService {
    private static final int FUEL_PER_HOP = 5;

    private final InMemoryUniverseCatalog catalog;
    private final InMemoryTransitMassLedger ledger;
    private final InMemoryPilotLocationStore locations;

    public TransitCommandService(
            InMemoryUniverseCatalog catalog,
            InMemoryTransitMassLedger ledger,
            InMemoryPilotLocationStore locations
    ) {
        this.catalog = catalog;
        this.ledger = ledger;
        this.locations = locations;
    }

    public TransitResult transit(String pilotId, String linkId, ShipTransitProfile profile) {
        TransitLinkDefinition link = catalog.requireLink(linkId);
        String currentSystem = locations.requireLocation(pilotId);
        String destination = destinationOf(link, currentSystem);
        if (destination == null) {
            throw new TransitRejectedException("WRONG_SYSTEM", "Pilot is not at either end of link " + linkId);
        }
        if (!profile.shipClass().withinCap(link.shipClassCap())) {
            throw new TransitRejectedException("SHIP_CLASS", "Ship class exceeds link cap " + link.shipClassCap());
        }
        if (profile.mass() > link.singleMassCap()) {
            throw new TransitRejectedException("MASS_CAP", "Ship mass exceeds single jump cap");
        }
        if (profile.fuelUnits() < FUEL_PER_HOP) {
            throw new TransitRejectedException("FUEL", "Insufficient fuel for transit");
        }
        if (!ledger.tryConsume(linkId, profile.mass())) {
            throw new TransitRejectedException("MASS_BUDGET", "Link remaining mass insufficient");
        }
        locations.setLocation(pilotId, destination);
        long remaining = ledger.remainingMass(linkId);
        return new TransitResult(
                pilotId,
                linkId,
                currentSystem,
                destination,
                profile.mass(),
                remaining,
                ledger.band(linkId),
                profile.fuelUnits() - FUEL_PER_HOP
        );
    }

    public MassBand massBand(String linkId) {
        catalog.requireLink(linkId);
        return ledger.band(linkId);
    }

    private static String destinationOf(TransitLinkDefinition link, String currentSystem) {
        if (link.fromSystemId().equals(currentSystem)) {
            return link.toSystemId();
        }
        if (link.toSystemId().equals(currentSystem)) {
            return link.fromSystemId();
        }
        return null;
    }
}
