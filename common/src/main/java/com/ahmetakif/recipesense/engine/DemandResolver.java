package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.ResourceIds;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class DemandResolver {
    public List<String> resolveOpenDemand(ColonyBridge colony, Collection<CrafterHutView> colonyHuts) {
        Objects.requireNonNull(colony, "colony must not be null");
        Objects.requireNonNull(colonyHuts, "colonyHuts must not be null");

        Set<String> alreadyKnownOutputs = new HashSet<>();
        for (CrafterHutView hut : colonyHuts) {
            for (String output : hut.currentOutputItemIds()) {
                String normalized = ResourceIds.normalizeItemId(output);
                if (!normalized.isEmpty()) {
                    alreadyKnownOutputs.add(normalized);
                }
            }
        }

        Set<String> unresolved = new LinkedHashSet<>();
        for (String requestedItemId : colony.getOpenRequestedItemIds()) {
            String normalized = ResourceIds.normalizeItemId(requestedItemId);
            if (!normalized.isEmpty() && !alreadyKnownOutputs.contains(normalized)) {
                unresolved.add(normalized);
            }
        }
        return List.copyOf(unresolved);
    }
}
