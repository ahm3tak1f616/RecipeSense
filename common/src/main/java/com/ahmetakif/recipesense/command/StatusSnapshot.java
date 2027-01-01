package com.ahmetakif.recipesense.command;

import com.ahmetakif.recipesense.api.TeachingMode;

import java.util.Objects;

public record StatusSnapshot(
        String dimensionId,
        int colonyId,
        String colonyName,
        boolean enabled,
        boolean colonyPaused,
        TeachingMode teachingMode,
        int reservedFreeSlots,
        int maxRecipesPerScan,
        int scanIntervalTicks,
        int crafterModuleCount,
        int totalRecipesOnHuts,
        int autoTrackedRecipes,
        int manualRecipes,
        int totalAvailableSlots,
        int openDemandCount
) {
    public StatusSnapshot(
            String dimensionId,
            int colonyId,
            String colonyName,
            boolean enabled,
            TeachingMode teachingMode,
            int reservedFreeSlots,
            int maxRecipesPerScan,
            int scanIntervalTicks,
            int crafterModuleCount,
            int totalRecipesOnHuts,
            int autoTrackedRecipes,
            int manualRecipes,
            int totalAvailableSlots,
            int openDemandCount
    ) {
        this(
                dimensionId,
                colonyId,
                colonyName,
                enabled,
                false,
                teachingMode,
                reservedFreeSlots,
                maxRecipesPerScan,
                scanIntervalTicks,
                crafterModuleCount,
                totalRecipesOnHuts,
                autoTrackedRecipes,
                manualRecipes,
                totalAvailableSlots,
                openDemandCount
        );
    }

    public StatusSnapshot {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(colonyName, "colonyName must not be null");
        Objects.requireNonNull(teachingMode, "teachingMode must not be null");
        if (crafterModuleCount < 0 || totalRecipesOnHuts < 0 || autoTrackedRecipes < 0
                || manualRecipes < 0 || totalAvailableSlots < 0 || openDemandCount < 0) {
            throw new IllegalArgumentException("Status counts must be non-negative");
        }
    }

    public boolean isEffectivelyEnabled() {
        return enabled && !colonyPaused;
    }
}
