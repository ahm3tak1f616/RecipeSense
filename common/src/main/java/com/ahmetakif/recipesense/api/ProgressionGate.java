package com.ahmetakif.recipesense.api;

import java.util.Objects;
import java.util.Set;

public record ProgressionGate(
        int minBuildingLevel,
        int maxBuildingLevel,
        Set<String> requiredResearchIds,
        Set<String> excludedResearchIds
) {
    public static final ProgressionGate UNRESTRICTED = new ProgressionGate(0, Integer.MAX_VALUE, Set.of(), Set.of());

    public ProgressionGate {
        Objects.requireNonNull(requiredResearchIds, "requiredResearchIds must not be null");
        Objects.requireNonNull(excludedResearchIds, "excludedResearchIds must not be null");
        if (minBuildingLevel < 0) {
            throw new IllegalArgumentException("minBuildingLevel must be non-negative, got " + minBuildingLevel);
        }
        if (maxBuildingLevel < minBuildingLevel) {
            throw new IllegalArgumentException("maxBuildingLevel must be >= minBuildingLevel");
        }
        requiredResearchIds = Set.copyOf(requiredResearchIds);
        excludedResearchIds = Set.copyOf(excludedResearchIds);
    }
}
