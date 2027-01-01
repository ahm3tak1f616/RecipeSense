package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.ProgressionGate;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.command.StatusSnapshot;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.ahmetakif.recipesense.engine.EligibilityFilter;
import com.ahmetakif.recipesense.engine.RecipeSenseEngine;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RecipeSenseEngineEdgeCasesTest {
    @Test
    void autoPruneDoesNotEvictWhenScanBudgetIsZero() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(0)
                .autoPruneUnused(true)
                .protectManualRecipes(false)
                .maxRecipesPerScan(1)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 1);
        hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));
        colony.addOpenRequest("minecraft:stick");
        colony.addOpenRequest("minecraft:chest");

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(1, report.totalTaught());
        assertEquals("minecraft:stick", report.taught().get(0).outputItemId());
        assertEquals(1, hut.currentRecipes().size());
        assertTrue(hut.currentOutputItemIds().contains("minecraft:stick"));
        assertEquals(1, report.skippedCounts().getOrDefault(SkipReason.SCAN_RATE_LIMITED, 0));
    }

    @Test
    void choiceSetTagDemandTeachesOnlyOneAlternative() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(0)
                .maxRecipesPerScan(10)
                .build();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, new TaughtRecipeTracker());

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 16);
        colony.addCandidate(TestColonyFixtures.craftingRecipe("modded:fancy_planks"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:spruce_planks"));
        colony.addOpenDemandGroup(Set.of("modded:fancy_planks", "minecraft:oak_planks", "minecraft:spruce_planks"));

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(1, report.totalTaught());
        assertTrue(report.taught().get(0).outputItemId().startsWith("minecraft:"));
        assertEquals(1, hut.currentRecipes().size());
    }

    @Test
    void multiGateProgressionUsesOrSemanticsAcrossCustomRecipes() {
        EligibilityFilter filter = new EligibilityFilter();
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:blacksmith", 2, 10);

        ProgressionGate beforeResearch = new ProgressionGate(1, 5, Set.of(), Set.of("minecolonies:upgrade"));
        ProgressionGate afterResearch = new ProgressionGate(1, 5, Set.of("minecolonies:upgrade"), Set.of());
        RecipeCandidate candidate = new RecipeCandidate(
                "minecraft:shield", "minecraft:shield", 1, RecipeKind.CRAFTING,
                Set.of(), 1, 5, Set.of(), Set.of("minecolonies:upgrade"),
                List.of(beforeResearch, afterResearch)
        );

        assertEquals(Optional.empty(), filter.evaluate(colony, hut, candidate, RecipeSenseConfigData.defaults()));
        colony.completeResearch("minecolonies:upgrade");
        assertEquals(Optional.empty(), filter.evaluate(colony, hut, candidate, RecipeSenseConfigData.defaults()));
    }

    @Test
    void perColonyPauseOnlyStopsTargetColony() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder().reservedFreeSlots(0).build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge paused = new TestColonyFixtures.FakeColonyBridge("minecraft:overworld", 1, "One");
        paused.addHut("0,64,0", "crafting", "minecolonies:baker", 2, 4);
        paused.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));
        paused.addOpenRequest("minecraft:bread");

        TestColonyFixtures.FakeColonyBridge active = new TestColonyFixtures.FakeColonyBridge("minecraft:overworld", 2, "Two");
        active.addHut("0,64,0", "crafting", "minecolonies:baker", 2, 4);
        active.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));
        active.addOpenRequest("minecraft:bread");

        assertTrue(tracker.toggleColonyPaused("minecraft:overworld", 1));
        SyncReport pausedReport = engine.scanColony(paused, false);
        SyncReport activeReport = engine.scanColony(active, false);
        StatusSnapshot status = engine.getStatus(paused);

        assertFalse(pausedReport.enabled());
        assertEquals(0, pausedReport.totalTaught());
        assertTrue(status.colonyPaused());
        assertFalse(status.isEffectivelyEnabled());
        assertTrue(activeReport.enabled());
        assertEquals(1, activeReport.totalTaught());
    }

    @Test
    void deterministicHutOrderingPrefersHigherLevelHut() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder().reservedFreeSlots(0).build();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, new TaughtRecipeTracker());

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView low = colony.addHut("0,64,0", "crafting", "minecolonies:sawmill", 1, 4);
        TestColonyFixtures.FakeCrafterHutView high = colony.addHut("10,64,0", "crafting", "minecolonies:sawmill", 4, 4);
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addOpenRequest("minecraft:stick");

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(1, report.totalTaught());
        assertTrue(low.currentRecipes().isEmpty());
        assertEquals(1, high.currentRecipes().size());
    }

    @Test
    void handlesBridgeFailuresGracefullyWithoutTrackingTokens() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder().reservedFreeSlots(0).build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("0,64,0", "crafting", "minecolonies:baker", 2, 4);
        hut.setCanBeAddedPredicate(token -> false);
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));
        colony.addOpenRequest("minecraft:bread");

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(0, report.totalTaught());
        assertEquals(1, report.skippedCounts().getOrDefault(SkipReason.INCOMPATIBLE_WITH_MODULE, 0));
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));
    }
}
