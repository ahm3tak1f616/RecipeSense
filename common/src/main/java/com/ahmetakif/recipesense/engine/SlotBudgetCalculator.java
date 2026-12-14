package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;

import java.util.Objects;

public final class SlotBudgetCalculator {
    public int computeAvailableSlots(int maxRecipes, int currentRecipeCount, int reservedFreeSlots) {
        int clampedMax = Math.max(0, maxRecipes);
        int clampedReserved = Math.max(0, reservedFreeSlots);
        int usableCap = Math.max(0, clampedMax - clampedReserved);
        return Math.max(0, usableCap - Math.max(0, currentRecipeCount));
    }

    public int computeAvailableSlots(CrafterHutView hut, ConfigBridge config) {
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(config, "config must not be null");
        return computeAvailableSlots(hut.maxRecipes(), hut.currentRecipes().size(), config.getReservedFreeSlots());
    }
}
