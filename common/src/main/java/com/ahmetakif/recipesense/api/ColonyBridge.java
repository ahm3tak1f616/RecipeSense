package com.ahmetakif.recipesense.api;

import java.util.List;
import java.util.Set;

public interface ColonyBridge {
    String dimensionId();

    int colonyId();

    String colonyName();

    List<CrafterHutView> getCrafterHuts();

    Set<String> getOpenRequestedItemIds();

    List<RecipeCandidate> findCandidatesForOutput(CrafterHutView hut, String outputItemId);

    boolean hasCompletedResearch(String researchId);
}
