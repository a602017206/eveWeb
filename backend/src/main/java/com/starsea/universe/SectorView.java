package com.starsea.universe;

import java.util.List;

public record SectorView(String centerSystemId, int hops, List<SystemDefinition> systems, List<TransitLinkDefinition> links) {
}
