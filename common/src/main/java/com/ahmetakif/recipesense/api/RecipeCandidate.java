package com.ahmetakif.recipesense.api;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record RecipeCandidate(
        String recipeId,
        String outputItemId,
        int outputCount,
        RecipeKind kind,
        Set<String> outputItemTags,
        int minBuildingLevel,
        int maxBuildingLevel,
        Set<String> requiredResearchIds,
        Set<String> excludedResearchIds,
        List<ProgressionGate> progressionGates
) {
    public RecipeCandidate(
            String recipeId,
            String outputItemId,
            int outputCount,
            RecipeKind kind,
            Set<String> outputItemTags,
            int minBuildingLevel,
            int maxBuildingLevel,
            Set<String> requiredResearchIds,
            Set<String> excludedResearchIds
    ) {
        this(
                recipeId,
                outputItemId,
                outputCount,
                kind,
                outputItemTags,
                minBuildingLevel,
                maxBuildingLevel,
                requiredResearchIds,
                excludedResearchIds,
                List.of(new ProgressionGate(
                        minBuildingLevel,
                        maxBuildingLevel,
                        requiredResearchIds,
                        excludedResearchIds
                ))
        );
    }

    public RecipeCandidate {
        Objects.requireNonNull(recipeId, "recipeId must not be null");
        Objects.requireNonNull(outputItemId, "outputItemId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(outputItemTags, "outputItemTags must not be null");
        Objects.requireNonNull(requiredResearchIds, "requiredResearchIds must not be null");
        Objects.requireNonNull(excludedResearchIds, "excludedResearchIds must not be null");
        Objects.requireNonNull(progressionGates, "progressionGates must not be null");
        if (outputCount <= 0) {
            throw new IllegalArgumentException("outputCount must be positive, got " + outputCount);
        }
        if (minBuildingLevel < 0) {
            throw new IllegalArgumentException("minBuildingLevel must be non-negative, got " + minBuildingLevel);
        }
        if (maxBuildingLevel < minBuildingLevel) {
            throw new IllegalArgumentException("maxBuildingLevel must be >= minBuildingLevel");
        }
        outputItemTags = Set.copyOf(outputItemTags);
        requiredResearchIds = Set.copyOf(requiredResearchIds);
        excludedResearchIds = Set.copyOf(excludedResearchIds);
        progressionGates = List.copyOf(progressionGates);
    }

    public List<ProgressionGate> effectiveGates() {
        if (!progressionGates.isEmpty()) {
            return progressionGates;
        }
        return List.of(new ProgressionGate(minBuildingLevel, maxBuildingLevel, requiredResearchIds, excludedResearchIds));
    }
}
