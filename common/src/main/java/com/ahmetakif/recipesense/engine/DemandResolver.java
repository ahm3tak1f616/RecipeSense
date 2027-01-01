package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.ResourceIds;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class DemandResolver {
    public List<List<String>> resolveOpenDemandGroups(ColonyBridge colony, Collection<CrafterHutView> colonyHuts) {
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

        Set<List<String>> uniqueGroups = new LinkedHashSet<>();
        for (Set<String> rawGroup : colony.getOpenDemandGroups()) {
            List<String> ranked = RecipeRanking.rankDemandAlternatives(rawGroup);
            if (ranked.isEmpty()) {
                continue;
            }
            boolean satisfied = false;
            for (String candidateItem : ranked) {
                if (alreadyKnownOutputs.contains(candidateItem)) {
                    satisfied = true;
                    break;
                }
            }
            if (!satisfied) {
                uniqueGroups.add(ranked);
            }
        }
        return List.copyOf(uniqueGroups);
    }

    public List<String> resolveOpenDemand(ColonyBridge colony, Collection<CrafterHutView> colonyHuts) {
        List<List<String>> groups = resolveOpenDemandGroups(colony, colonyHuts);
        if (groups.isEmpty()) {
            return List.of();
        }
        List<String> representatives = new ArrayList<>(groups.size());
        Set<String> seen = new LinkedHashSet<>();
        for (List<String> group : groups) {
            String first = group.get(0);
            if (seen.add(first)) {
                representatives.add(first);
            }
        }
        return List.copyOf(representatives);
    }
}
