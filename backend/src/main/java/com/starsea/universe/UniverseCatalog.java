package com.starsea.universe;

import java.util.List;

public record UniverseCatalog(List<SystemDefinition> systems, List<TransitLinkDefinition> links) {
}
