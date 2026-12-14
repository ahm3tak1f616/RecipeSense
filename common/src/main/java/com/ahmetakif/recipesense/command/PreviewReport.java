package com.ahmetakif.recipesense.command;

import com.ahmetakif.recipesense.api.HutModuleKey;
import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.api.TeachingMode;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record PreviewReport(
        String dimensionId,
        int colonyId,
        String colonyName,
        boolean enabled,
        TeachingMode teachingMode,
        List<PlannedEntry> planned,
        Map<SkipReason, Integer> skippedCounts
) {
    public record PlannedEntry(
            HutModuleKey moduleKey,
            String hutDisplayName,
            String recipeId,
            String outputItemId,
            int outputCount
    ) {
        public PlannedEntry {
            Objects.requireNonNull(moduleKey, "moduleKey must not be null");
            Objects.requireNonNull(hutDisplayName, "hutDisplayName must not be null");
            Objects.requireNonNull(recipeId, "recipeId must not be null");
            Objects.requireNonNull(outputItemId, "outputItemId must not be null");
            if (outputCount <= 0) {
                throw new IllegalArgumentException("outputCount must be positive, got " + outputCount);
            }
        }
    }

    public PreviewReport {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(colonyName, "colonyName must not be null");
        Objects.requireNonNull(teachingMode, "teachingMode must not be null");
        Objects.requireNonNull(planned, "planned must not be null");
        Objects.requireNonNull(skippedCounts, "skippedCounts must not be null");
        for (Integer count : skippedCounts.values()) {
            if (count == null || count < 0) {
                throw new IllegalArgumentException("Skip counts must be non-negative");
            }
        }
        planned = List.copyOf(planned);
        skippedCounts = Map.copyOf(skippedCounts);
    }

    public int totalPlanned() {
        return planned.size();
    }

    public int totalSkipped() {
        return skippedCounts.values().stream().mapToInt(Integer::intValue).sum();
    }
}
