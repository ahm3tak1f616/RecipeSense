package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RecipeSenseConfigDataTest {
    @Test
    void defaultsMatchDocumentedValues() {
        RecipeSenseConfigData defaults = RecipeSenseConfigData.defaults();
        assertTrue(defaults.isEnabled());
        assertEquals(TeachingMode.DEMAND_DRIVEN, defaults.getTeachingMode());
        assertEquals(10, defaults.getScanIntervalSeconds());
        assertEquals(200, defaults.getScanIntervalTicks());
        assertEquals(2, defaults.getReservedFreeSlots());
        assertEquals(3, defaults.getMaxRecipesPerScan());
        assertTrue(defaults.isProtectManualRecipes());
        assertTrue(defaults.isRespectBuildingLevel());
        assertTrue(defaults.isRespectResearch());
        assertTrue(defaults.isAllowModdedRecipes());
    }

    @Test
    void clampsRangesAndNormalizesSets() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .teachingMode(null)
                .scanIntervalSeconds(999)
                .reservedFreeSlots(-5)
                .maxRecipesPerScan(0)
                .blacklistedHuts(Arrays.asList("Sawmill", " ", "minecolonies:BLACKSMITH"))
                .itemWhitelist(Arrays.asList("stick", "MINECRAFT:OAK_PLANKS"))
                .modBlacklist(Arrays.asList("Create:Brass", ""))
                .tagBlacklist(Arrays.asList("#c:ingots/brass"))
                .build();

        assertEquals(TeachingMode.DEMAND_DRIVEN, config.getTeachingMode());
        assertEquals(RecipeSenseConfigData.MAX_SCAN_INTERVAL_SECONDS, config.getScanIntervalSeconds());
        assertEquals(0, config.getReservedFreeSlots());
        assertEquals(1, config.getMaxRecipesPerScan());
        assertEquals(Set.of("minecolonies:sawmill", "minecolonies:blacksmith"), config.getBlacklistedHuts());
        assertEquals(Set.of("minecraft:stick", "minecraft:oak_planks"), config.getItemWhitelist());
        assertEquals(Set.of("create"), config.getModBlacklist());
        assertEquals(Set.of("c:ingots/brass"), config.getTagBlacklist());
        assertThrows(UnsupportedOperationException.class, () -> config.getModBlacklist().add("other"));
    }
}
