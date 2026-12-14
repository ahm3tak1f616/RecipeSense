package com.ahmetakif.recipesense.api;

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
        Set<String> excludedResearchIds
) {
    public RecipeCandidate {
        Objects.requireNonNull(recipeId, "recipeId must not be null");
        Objects.requireNonNull(outputItemId, "outputItemId must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(outputItemTags, "outputItemTags must not be null");
        Objects.requireNonNull(requiredResearchIds, "requiredResearchIds must not be null");
        Objects.requireNonNull(excludedResearchIds, "excludedResearchIds must not be null");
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
    }
}
