package com.ahmetakif.recipesense.api;

import java.util.Objects;

public record HutModuleKey(
        String dimensionId,
        int colonyId,
        String buildingKey,
        String moduleKey
) {
    public HutModuleKey {
        Objects.requireNonNull(dimensionId, "dimensionId must not be null");
        Objects.requireNonNull(buildingKey, "buildingKey must not be null");
        Objects.requireNonNull(moduleKey, "moduleKey must not be null");
        dimensionId = dimensionId.trim();
        buildingKey = buildingKey.trim();
        moduleKey = moduleKey.trim();
        if (dimensionId.isEmpty() || buildingKey.isEmpty() || moduleKey.isEmpty()) {
            throw new IllegalArgumentException("HutModuleKey components must not be blank");
        }
    }

    public HutModuleKey(int colonyId, String buildingKey, String moduleKey) {
        this("minecraft:overworld", colonyId, buildingKey, moduleKey);
    }
}
