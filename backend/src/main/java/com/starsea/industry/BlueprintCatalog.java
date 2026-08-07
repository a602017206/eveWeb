package com.starsea.industry;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class BlueprintCatalog {
    private final Map<String, BlueprintDefinition> byTypeId = new ConcurrentHashMap<>();

    public BlueprintCatalog(Collection<BlueprintDefinition> definitions) {
        for (BlueprintDefinition definition : definitions) {
            byTypeId.put(definition.blueprintTypeId(), definition);
        }
    }

    public Optional<BlueprintDefinition> find(String blueprintTypeId) {
        return Optional.ofNullable(byTypeId.get(blueprintTypeId));
    }

    public BlueprintDefinition require(String blueprintTypeId) {
        return find(blueprintTypeId)
                .orElseThrow(() -> new IndustryRejectedException("UNKNOWN_BLUEPRINT", "Unknown blueprint " + blueprintTypeId));
    }

    public Collection<BlueprintDefinition> all() {
        return byTypeId.values();
    }
}
