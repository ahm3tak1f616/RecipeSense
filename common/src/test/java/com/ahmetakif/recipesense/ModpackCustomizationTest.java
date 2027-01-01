package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.command.InspectReport;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.ahmetakif.recipesense.engine.EligibilityFilter;
import com.ahmetakif.recipesense.engine.RecipeSenseEngine;
import com.ahmetakif.recipesense.engine.StapleResolver;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ModpackCustomizationTest {
    @Test
    void enforcesHutWhitelistMinLevelRecipeBlacklistAndStorageUnpacking() {
        EligibilityFilter filter = new EligibilityFilter();
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Pack");
        TestColonyFixtures.FakeCrafterHutView sawmill = colony.addHut("0,64,0", "crafting", "minecolonies:sawmill", 2, 10);
        TestColonyFixtures.FakeCrafterHutView baker = colony.addHut("10,64,0", "crafting", "minecolonies:baker", 2, 10);

        RecipeCandidate plank = TestColonyFixtures.craftingRecipe("minecraft:oak_planks");
        RecipeCandidate unpack = new RecipeCandidate(
                "minecraft:iron_ingot_from_iron_block", "minecraft:iron_ingot", 9,
                RecipeKind.CRAFTING, Set.of(), 0, 5, Set.of(), Set.of()
        );

        RecipeSenseConfigData hutWhitelist = RecipeSenseConfigData.builder()
                .whitelistedHuts(Set.of("sawmill"))
                .build();
        assertEquals(Optional.empty(), filter.evaluate(colony, sawmill, plank, hutWhitelist));
        assertEquals(Optional.of(SkipReason.HUT_NOT_WHITELISTED), filter.evaluate(colony, baker, plank, hutWhitelist));

        RecipeSenseConfigData minLevel = RecipeSenseConfigData.builder().minBuildingLevel(3).build();
        assertEquals(Optional.of(SkipReason.BUILDING_LEVEL_LOCKED), filter.evaluate(colony, sawmill, plank, minLevel));

        RecipeSenseConfigData recipeBlacklist = RecipeSenseConfigData.builder()
                .recipeIdBlacklist(Set.of("minecraft:oak_planks"))
                .build();
        assertEquals(Optional.of(SkipReason.RECIPE_BLACKLISTED), filter.evaluate(colony, sawmill, plank, recipeBlacklist));

        RecipeSenseConfigData avoidUnpack = RecipeSenseConfigData.builder().avoidStorageUnpacking(true).build();
        assertEquals(Optional.of(SkipReason.STORAGE_UNPACKING_DISABLED), filter.evaluate(colony, sawmill, unpack, avoidUnpack));
        RecipeSenseConfigData allowUnpack = RecipeSenseConfigData.builder().avoidStorageUnpacking(false).build();
        assertEquals(Optional.empty(), filter.evaluate(colony, sawmill, unpack, allowUnpack));
    }

    @Test
    void enforcesMaxAutoRecipesPerHutAndCustomStaples() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(0)
                .maxAutoRecipesPerHut(1)
                .maxRecipesPerScan(10)
                .customStaplesEntries(List.of("minecolonies:sawmill=minecraft:oak_fence,minecraft:chest"))
                .build();
        assertEquals(
                Map.of("minecolonies:sawmill", List.of("minecraft:oak_fence", "minecraft:chest")),
                config.getCustomStaples()
        );

        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Pack");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("0,64,0", "crafting", "minecolonies:sawmill", 3, 16);
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));

        SyncReport sim = engine.simulateDemand(colony, List.of(Set.of("minecraft:stick"), Set.of("minecraft:chest")), "all");
        assertEquals(1, sim.totalTaught());
        assertEquals(1, sim.skippedCounts().getOrDefault(SkipReason.HUT_AUTO_CAP_REACHED, 0));

        InspectReport inspect = engine.inspectItem(colony, "minecraft:chest");
        assertFalse(inspect.alreadyKnownInColony());
        assertEquals(SkipReason.HUT_AUTO_CAP_REACHED, inspect.hutDiagnoses().get(0).skipReason());

        StapleResolver staples = new StapleResolver();
        List<String> resolved = staples.resolveUntaughtStaples(hut, Set.of(), config.getCustomStaples());
        assertTrue(resolved.get(0).equals("minecraft:oak_fence"));
    }

    @Test
    void respectsDatapackBlacklistOutputTag() {
        EligibilityFilter filter = new EligibilityFilter();
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Pack");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("0,64,0", "crafting", "minecolonies:sawmill", 3, 10);
        RecipeCandidate tagged = new RecipeCandidate(
                "minecraft:beacon", "minecraft:beacon", 1,
                RecipeKind.CRAFTING, Set.of("recipesense:blacklisted_outputs"), 0, 5, Set.of(), Set.of()
        );
        assertEquals(Optional.of(SkipReason.ITEM_BLACKLISTED),
                filter.evaluate(colony, hut, tagged, RecipeSenseConfigData.defaults()));
    }
}
