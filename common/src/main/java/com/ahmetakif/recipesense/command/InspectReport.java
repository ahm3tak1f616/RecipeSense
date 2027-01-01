package com.ahmetakif.recipesense.command;

import com.ahmetakif.recipesense.api.HutModuleKey;
import com.ahmetakif.recipesense.api.SkipReason;

import java.util.List;
import java.util.Objects;

public record InspectReport(
        String dimensionId,
        int colonyId,
        String colonyName,
        String targetItemId,
        boolean alreadyKnownInColony,
        List<String> knownOnHuts,
        List<HutDiagnosis> hutDiagnoses
) {
    public record HutDiagnosis(
            HutModuleKey moduleKey,
            String hutDisplayName,
            String buildingTypeId,
            int buildingLevel,
            int availableSlots,
            boolean eligible,
            String chosenRecipeId,
            SkipReason skipReason
    ) {
        public HutDiagnosis {
            Objects.requireNonNull(moduleKey, "moduleKey must not be null");
            Objects.requireNonNull(hutDisplayName, "hutDisplayName must not be null");
            Objects.requireNonNull(buildingTypeId, "buildingTypeId must not be null");
        }
    }

    public InspectReport {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(colonyName, "colonyName must not be null");
        Objects.requireNonNull(targetItemId, "targetItemId must not be null");
        Objects.requireNonNull(knownOnHuts, "knownOnHuts must not be null");
        Objects.requireNonNull(hutDiagnoses, "hutDiagnoses must not be null");
        knownOnHuts = List.copyOf(knownOnHuts);
        hutDiagnoses = List.copyOf(hutDiagnoses);
    }
}
