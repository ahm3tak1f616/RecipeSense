package com.ahmetakif.recipesense.command;

import java.util.Objects;

public record ClearReport(
        String dimensionId,
        int colonyId,
        String colonyName,
        int removedRecipes,
        int modulesCleared,
        int preservedManualRecipes
) {
    public ClearReport {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(colonyName, "colonyName must not be null");
        if (removedRecipes < 0 || modulesCleared < 0 || preservedManualRecipes < 0) {
            throw new IllegalArgumentException("Clear counts must be non-negative");
        }
    }
}
