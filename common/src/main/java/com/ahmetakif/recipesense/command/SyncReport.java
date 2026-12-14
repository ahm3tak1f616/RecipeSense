package com.ahmetakif.recipesense.command;

import com.ahmetakif.recipesense.api.HutModuleKey;
import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.api.TeachingResult;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record SyncReport(
        String dimensionId,
        int colonyId,
        String colonyName,
        boolean enabled,
        TeachingMode teachingMode,
        List<TaughtEntry> taught,
        Map<SkipReason, Integer> skippedCounts,
        List<TeachingResult> moduleResults
) {
    public record TaughtEntry(
            HutModuleKey moduleKey,
            String hutDisplayName,
            String recipeId,
            String outputItemId,
            int outputCount,
            UUID recipeToken
    ) {
        public TaughtEntry {
            Objects.requireNonNull(moduleKey, "moduleKey must not be null");
            Objects.requireNonNull(hutDisplayName, "hutDisplayName must not be null");
            Objects.requireNonNull(recipeId, "recipeId must not be null");
            Objects.requireNonNull(outputItemId, "outputItemId must not be null");
            Objects.requireNonNull(recipeToken, "recipeToken must not be null");
            if (outputCount <= 0) {
                throw new IllegalArgumentException("outputCount must be positive, got " + outputCount);
            }
        }
    }

    public SyncReport {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(colonyName, "colonyName must not be null");
        Objects.requireNonNull(teachingMode, "teachingMode must not be null");
        Objects.requireNonNull(taught, "taught must not be null");
        Objects.requireNonNull(skippedCounts, "skippedCounts must not be null");
        Objects.requireNonNull(moduleResults, "moduleResults must not be null");
        for (Integer count : skippedCounts.values()) {
            if (count == null || count < 0) {
                throw new IllegalArgumentException("Skip counts must be non-negative");
            }
        }
        taught = List.copyOf(taught);
        skippedCounts = Map.copyOf(skippedCounts);
        moduleResults = List.copyOf(moduleResults);
    }

    public int totalTaught() {
        return taught.size();
    }

    public int totalSkipped() {
        return skippedCounts.values().stream().mapToInt(Integer::intValue).sum();
    }
}
