package com.ahmetakif.recipesense.api;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record TeachingResult(
        HutModuleKey moduleKey,
        List<UUID> taughtRecipes,
        Map<SkipReason, Integer> skippedCounts
) {
    public TeachingResult {
        Objects.requireNonNull(moduleKey, "moduleKey must not be null");
        Objects.requireNonNull(taughtRecipes, "taughtRecipes must not be null");
        Objects.requireNonNull(skippedCounts, "skippedCounts must not be null");
        for (Integer count : skippedCounts.values()) {
            if (count == null || count < 0) {
                throw new IllegalArgumentException("Skip counts must be non-negative");
            }
        }
        taughtRecipes = List.copyOf(taughtRecipes);
        skippedCounts = Map.copyOf(skippedCounts);
    }
}
