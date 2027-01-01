package com.ahmetakif.recipesense.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public interface ColonyBridge {
    String dimensionId();

    int colonyId();

    String colonyName();

    List<CrafterHutView> getCrafterHuts();

    Set<String> getOpenRequestedItemIds();

    default List<Set<String>> getOpenDemandGroups() {
        Set<String> flat = getOpenRequestedItemIds();
        if (flat == null || flat.isEmpty()) {
            return List.of();
        }
        List<Set<String>> groups = new ArrayList<>(flat.size());
        for (String item : flat) {
            if (item != null && !item.isBlank()) {
                groups.add(Set.of(item));
            }
        }
        return List.copyOf(groups);
    }

    List<RecipeCandidate> findCandidatesForOutput(CrafterHutView hut, String outputItemId);

    boolean hasCompletedResearch(String researchId);

    default boolean hasDatapackOutputWhitelist() {
        return false;
    }
}
