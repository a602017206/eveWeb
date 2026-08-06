package com.starsea.universe;

import java.util.List;

record SectorView(String centerSystemId, int hops, List<SystemDefinition> systems, List<TransitLinkDefinition> links) {
}
