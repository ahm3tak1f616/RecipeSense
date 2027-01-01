package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.SkipReason;
import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.command.ClearReport;
import com.ahmetakif.recipesense.command.PreviewReport;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.ahmetakif.recipesense.engine.RecipeSenseEngine;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RecipeSenseEngineTest {
    @Test
    void neverBreachesReservedFreeSlots() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(2)
                .maxRecipesPerScan(10)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 4);
        hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));

        colony.addOpenRequest("minecraft:stick");
        colony.addOpenRequest("minecraft:chest");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));

        SyncReport report = engine.scanColony(colony, false);

        assertEquals(1, report.totalTaught());
        assertEquals(2, hut.currentRecipes().size());
        assertEquals(1, report.skippedCounts().getOrDefault(SkipReason.SLOT_BUDGET_EXHAUSTED, 0));
    }

    @Test
    void clearAutoRecipesPreservesManualRecipes() {
        RecipeSenseConfigData config = RecipeSenseConfigData.defaults();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 8);
        UUID manualToken = hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));

        colony.addOpenRequest("minecraft:stick");
        colony.addOpenRequest("minecraft:chest");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));

        SyncReport sync = engine.scanColony(colony, false);
        assertEquals(2, sync.totalTaught());
        assertEquals(3, hut.currentRecipes().size());

        ClearReport cleared = engine.clearAutoRecipes(colony, "all");
        assertEquals(2, cleared.removedRecipes());
        assertEquals(1, cleared.modulesCleared());
        assertEquals(1, cleared.preservedManualRecipes());
        assertEquals(List.of(manualToken), hut.currentRecipes());
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));
    }

    @Test
    void enforcesMaxRecipesPerScanCap() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .maxRecipesPerScan(2)
                .reservedFreeSlots(0)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 4, 16);

        colony.addOpenRequest("minecraft:stick");
        colony.addOpenRequest("minecraft:chest");
        colony.addOpenRequest("minecraft:bowl");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bowl"));

        SyncReport firstPass = engine.scanColony(colony, false);
        assertEquals(2, firstPass.totalTaught());
        assertEquals(1, firstPass.skippedCounts().getOrDefault(SkipReason.SCAN_RATE_LIMITED, 0));

        SyncReport secondPass = engine.scanColony(colony, false);
        assertEquals(1, secondPass.totalTaught());
        assertEquals("minecraft:bowl", secondPass.taught().get(0).outputItemId());
    }

    @Test
    void manualOnlyModeSkipsAutoScanButRunsExplicitSync() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .teachingMode(TeachingMode.MANUAL_ONLY)
                .reservedFreeSlots(0)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:baker", 2, 4);
        colony.addOpenRequest("minecraft:bread");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));

        SyncReport autoScan = engine.scanColony(colony, false);
        assertEquals(0, autoScan.totalTaught());
        assertTrue(hut.currentRecipes().isEmpty());

        SyncReport manualSync = engine.syncColony(colony, "all");
        assertEquals(1, manualSync.totalTaught());
        assertEquals(1, hut.currentRecipes().size());
    }

    @Test
    void dryRunMatchesRealPlanWithoutMutatingBridgeOrTracker() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .teachingMode(TeachingMode.PROACTIVE)
                .reservedFreeSlots(2)
                .maxRecipesPerScan(3)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:baker", 3, 8);
        colony.addOpenRequest("minecraft:pumpkin_pie");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:pumpkin_pie"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));

        PreviewReport preview = engine.previewColony(colony);
        SyncReport dryRunScan = engine.scanColony(colony, true);

        assertEquals(2, preview.totalPlanned());
        assertEquals(2, dryRunScan.totalTaught());
        assertTrue(hut.registeredRecipeIds().isEmpty());
        assertTrue(hut.addedTokens().isEmpty());
        assertTrue(hut.currentRecipes().isEmpty());
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));

        SyncReport realScan = engine.scanColony(colony, false);
        assertEquals(
                preview.planned().stream().map(PreviewReport.PlannedEntry::recipeId).toList(),
                realScan.taught().stream().map(SyncReport.TaughtEntry::recipeId).toList()
        );
        assertEquals(preview.skippedCounts(), realScan.skippedCounts());
        assertEquals(2, tracker.getTrackedCountForColony("minecraft:overworld", 1));
    }

    @Test
    void twoStageCheckSkipsRegisteringIncompatibleRecipes() {
        RecipeSenseConfigData config = RecipeSenseConfigData.defaults();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 8);
        hut.setCompatibilityPredicate(candidate -> !"minecraft:stone".equals(candidate.outputItemId()));

        colony.addOpenRequest("minecraft:stone");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stone"));

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(0, report.totalTaught());
        assertEquals(1, report.skippedCounts().getOrDefault(SkipReason.INCOMPATIBLE_WITH_MODULE, 0));
        assertTrue(hut.registeredRecipeIds().isEmpty());
    }

    @Test
    void multiModuleBuildingTracksBudgetsAndTokensIndependently() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(1)
                .maxRecipesPerScan(10)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView crafting = colony.addHut("10,64,20", "crafting", "minecolonies:cook", 2, 2);
        TestColonyFixtures.FakeCrafterHutView smelting = colony.addHut("10,64,20", "smelting", "minecolonies:cook", 2, 3);

        crafting.setCompatibilityPredicate(candidate -> candidate.kind() == com.ahmetakif.recipesense.api.RecipeKind.CRAFTING);
        smelting.setCompatibilityPredicate(candidate -> candidate.kind() == com.ahmetakif.recipesense.api.RecipeKind.SMELTING);

        crafting.addLocalCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));
        crafting.addLocalCandidate(TestColonyFixtures.craftingRecipe("minecraft:cookie"));
        smelting.addLocalCandidate(TestColonyFixtures.smeltingRecipe("minecraft:cooked_beef"));
        smelting.addLocalCandidate(TestColonyFixtures.smeltingRecipe("minecraft:cooked_porkchop"));

        colony.addOpenRequest("minecraft:bread");
        colony.addOpenRequest("minecraft:cookie");
        colony.addOpenRequest("minecraft:cooked_beef");
        colony.addOpenRequest("minecraft:cooked_porkchop");

        SyncReport report = engine.scanColony(colony, false);

        assertEquals(1, crafting.currentRecipes().size());
        assertEquals(2, smelting.currentRecipes().size());
        assertEquals(3, report.totalTaught());
        assertEquals(1, tracker.getTrackedTokens(crafting.key()).size());
        assertEquals(2, tracker.getTrackedTokens(smelting.key()).size());

        ClearReport clearedCrafting = engine.clearAutoRecipes(colony, "crafting");
        assertEquals(1, clearedCrafting.removedRecipes());
        assertTrue(crafting.currentRecipes().isEmpty());
        assertEquals(2, smelting.currentRecipes().size());
        assertFalse(tracker.getTrackedTokens(smelting.key()).isEmpty());
    }

    @Test
    void doesNotTreatReAddedManualRecipeAsAutoTaught() {
        RecipeSenseConfigData config = RecipeSenseConfigData.defaults();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:baker", 3, 8);
        colony.addOpenRequest("minecraft:bread");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bread"));

        engine.scanColony(colony, false);
        assertEquals(1, hut.currentRecipes().size());
        UUID token = hut.currentRecipes().get(0);

        hut.deleteRecipeFromUi(token);
        colony.clearOpenRequests();
        engine.scanColony(colony, false);
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));

        UUID reAddedManualToken = hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:bread"));
        assertEquals(token, reAddedManualToken);

        ClearReport cleared = engine.clearAutoRecipes(colony, "all");
        assertEquals(0, cleared.removedRecipes());
        assertEquals(1, cleared.preservedManualRecipes());
        assertEquals(Set.of(token), Set.copyOf(hut.currentRecipes()));
    }

    @Test
    void proactiveStaplesDisabledSkipsStaplesWhileTeachingDemand() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .teachingMode(TeachingMode.PROACTIVE)
                .proactiveStaples(false)
                .reservedFreeSlots(0)
                .maxRecipesPerScan(10)
                .build();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, new TaughtRecipeTracker());

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 16);
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));
        colony.addOpenRequest("minecraft:chest");

        SyncReport report = engine.scanColony(colony, false);
        assertEquals(1, report.totalTaught());
        assertEquals("minecraft:chest", report.taught().get(0).outputItemId());
        assertFalse(hut.currentOutputItemIds().contains("minecraft:oak_planks"));
    }

    @Test
    void autoPruneUnusedReclaimsAutoSlotWhileProtectingManualRecipes() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .reservedFreeSlots(2)
                .autoPruneUnused(true)
                .protectManualRecipes(true)
                .maxRecipesPerScan(10)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 4);
        UUID manualToken = hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));

        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));
        colony.addOpenRequest("minecraft:stick");

        assertEquals(1, engine.scanColony(colony, false).totalTaught());
        assertEquals(2, hut.currentRecipes().size());

        colony.clearOpenRequests();
        colony.addOpenRequest("minecraft:chest");

        SyncReport prunedScan = engine.scanColony(colony, false);
        assertEquals(1, prunedScan.totalTaught());
        assertEquals("minecraft:chest", prunedScan.taught().get(0).outputItemId());
        assertEquals(2, hut.currentRecipes().size());
        assertTrue(hut.currentRecipes().contains(manualToken));
        assertFalse(hut.currentOutputItemIds().contains("minecraft:stick"));
        assertEquals(1, tracker.getTrackedCountForColony("minecraft:overworld", 1));

        colony.addOpenRequest("minecraft:stick");
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:bowl"));
        colony.addOpenRequest("minecraft:bowl");
        SyncReport allActive = engine.scanColony(colony, false);
        assertEquals(0, allActive.totalTaught());
        assertTrue(hut.currentRecipes().contains(manualToken));
    }

    @Test
    void protectManualRecipesToggleControlsManualEvictionAndMatchesDryRun() {
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 4);
        UUID manualPlanks = hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));
        UUID manualSticks = hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:chest"));
        colony.addOpenRequest("minecraft:chest");

        RecipeSenseConfigData protectedConfig = RecipeSenseConfigData.builder()
                .reservedFreeSlots(2)
                .autoPruneUnused(true)
                .protectManualRecipes(true)
                .build();
        RecipeSenseEngine protectedEngine = new RecipeSenseEngine(() -> protectedConfig, new TaughtRecipeTracker());
        SyncReport blocked = protectedEngine.scanColony(colony, false);
        assertEquals(0, blocked.totalTaught());
        assertEquals(List.of(manualPlanks, manualSticks), hut.currentRecipes());

        RecipeSenseConfigData unprotectedConfig = RecipeSenseConfigData.builder()
                .reservedFreeSlots(2)
                .autoPruneUnused(true)
                .protectManualRecipes(false)
                .build();
        RecipeSenseEngine unprotectedEngine = new RecipeSenseEngine(() -> unprotectedConfig, new TaughtRecipeTracker());

        PreviewReport preview = unprotectedEngine.previewColony(colony);
        assertEquals(1, preview.totalPlanned());
        assertEquals(List.of(manualPlanks, manualSticks), hut.currentRecipes());

        SyncReport evicted = unprotectedEngine.scanColony(colony, false);
        assertEquals(1, evicted.totalTaught());
        assertEquals("minecraft:chest", evicted.taught().get(0).outputItemId());
        assertEquals(2, hut.currentRecipes().size());
        assertFalse(hut.currentRecipes().contains(manualPlanks));
        assertTrue(hut.currentRecipes().contains(manualSticks));
    }

    @Test
    void demolishedHutPrunesOrphanedTrackerEntriesOnNextScan() {
        RecipeSenseConfigData config = RecipeSenseConfigData.defaults();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView sawmill = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 4, 8);
        colony.addHut("20,64,20", "crafting", "minecolonies:baker", 3, 8);

        colony.addCandidate(TestColonyFixtures.craftingRecipe("minecraft:stick"));
        colony.addOpenRequest("minecraft:stick");

        assertEquals(1, engine.scanColony(colony, false).totalTaught());
        assertEquals(1, tracker.getTrackedCountForColony("minecraft:overworld", 1));
        assertEquals(1, sawmill.currentRecipes().size());
        tracker.consumeDirty();

        colony.removeHut(sawmill);
        colony.clearOpenRequests();

        engine.scanColony(colony, false);
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));
        assertTrue(tracker.consumeDirty());
        assertTrue(tracker.snapshot().isEmpty());
    }

    @Test
    void neverTeachesSecondRecipeForOutputAlreadyCraftedOnModule() {
        RecipeSenseConfigData config = RecipeSenseConfigData.builder()
                .teachingMode(TeachingMode.PROACTIVE)
                .reservedFreeSlots(0)
                .maxRecipesPerScan(10)
                .build();
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        RecipeSenseEngine engine = new RecipeSenseEngine(() -> config, tracker);

        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 16);

        colony.addCandidate(TestColonyFixtures.craftingRecipeWithId("minecraft:oak_planks", "minecraft:oak_planks"));
        colony.addCandidate(TestColonyFixtures.craftingRecipeWithId("modded:oak_planks_from_bark", "minecraft:oak_planks"));
        colony.addOpenRequest("minecraft:oak_planks");

        SyncReport first = engine.scanColony(colony, false);
        assertEquals(1, first.totalTaught());
        assertEquals(1, hut.currentRecipes().size());

        SyncReport second = engine.scanColony(colony, false);
        assertEquals(0, second.totalTaught());
        assertEquals(1, hut.currentRecipes().size());

        TestColonyFixtures.FakeColonyBridge manualColony = new TestColonyFixtures.FakeColonyBridge(2, "Beta");
        TestColonyFixtures.FakeCrafterHutView manualHut = manualColony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 3, 16);
        manualHut.seedManualRecipe(TestColonyFixtures.craftingRecipeWithId("modded:oak_planks_from_bark", "minecraft:oak_planks"));
        manualColony.addCandidate(TestColonyFixtures.craftingRecipeWithId("minecraft:oak_planks", "minecraft:oak_planks"));
        manualColony.addCandidate(TestColonyFixtures.craftingRecipeWithId("modded:oak_planks_from_bark", "minecraft:oak_planks"));
        manualColony.addOpenRequest("minecraft:oak_planks");

        SyncReport manualPass = engine.scanColony(manualColony, false);
        assertEquals(0, manualPass.totalTaught());
        assertEquals(1, manualHut.currentRecipes().size());
    }
}
