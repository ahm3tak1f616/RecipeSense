package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.HutModuleKey;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TaughtRecipeTrackerTest {
    @Test
    void isolatesTokensPerModuleAndRoundTripsSnapshots() {
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        HutModuleKey crafting = new HutModuleKey(1, "10,64,20", "crafting");
        HutModuleKey smelting = new HutModuleKey(1, "10,64,20", "smelting");

        UUID t1 = UUID.randomUUID();
        UUID t2 = UUID.randomUUID();
        tracker.recordTaught(crafting, t1);
        tracker.recordTaught(smelting, t2);

        assertTrue(tracker.isAutoTaught(crafting, t1));
        assertFalse(tracker.isAutoTaught(crafting, t2));
        assertEquals(2, tracker.getTrackedCountForColony("minecraft:overworld", 1));

        List<TaughtRecipeTracker.ModuleSnapshot> saved = tracker.snapshot();
        TaughtRecipeTracker restored = new TaughtRecipeTracker();
        restored.restore(saved);

        assertTrue(restored.isAutoTaught(crafting, t1));
        assertTrue(restored.isAutoTaught(smelting, t2));
        assertEquals(Set.of(t1), restored.getTrackedTokens(crafting));
    }

    @Test
    void retainPresentPrunesExternallyRemovedTokens() {
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        HutModuleKey key = new HutModuleKey(1, "10,64,20", "crafting");

        UUID deletedInUi = UUID.randomUUID();
        UUID stillPresent = UUID.randomUUID();
        tracker.recordTaught(key, deletedInUi);
        tracker.recordTaught(key, stillPresent);

        tracker.retainPresent(key, List.of(stillPresent));

        assertFalse(tracker.isAutoTaught(key, deletedInUi));
        assertTrue(tracker.isAutoTaught(key, stillPresent));
    }

    @Test
    void tracksDirtyOnlyOnActualMutations() {
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        HutModuleKey key = new HutModuleKey(1, "10,64,20", "crafting");
        UUID token = UUID.randomUUID();

        assertFalse(tracker.consumeDirty());
        tracker.recordTaught(key, token);
        assertTrue(tracker.consumeDirty());
        assertFalse(tracker.consumeDirty());

        tracker.recordTaught(key, token);
        assertFalse(tracker.consumeDirty());

        tracker.retainPresent(key, List.of(token));
        assertFalse(tracker.consumeDirty());

        TaughtRecipeTracker restored = new TaughtRecipeTracker();
        restored.restore(tracker.snapshot());
        assertFalse(restored.consumeDirty());

        restored.removeTaught(key, token);
        assertTrue(restored.consumeDirty());
    }

    @Test
    void retainColonyModulesAndClearColonyIsolateDimensions() {
        TaughtRecipeTracker tracker = new TaughtRecipeTracker();
        HutModuleKey keep = new HutModuleKey("minecraft:overworld", 1, "10,64,20", "crafting");
        HutModuleKey demolished = new HutModuleKey("minecraft:overworld", 1, "30,64,20", "crafting");
        HutModuleKey netherColony = new HutModuleKey("minecraft:the_nether", 1, "10,64,20", "crafting");

        tracker.recordTaught(keep, UUID.randomUUID());
        tracker.recordTaught(demolished, UUID.randomUUID());
        tracker.recordTaught(netherColony, UUID.randomUUID());
        tracker.consumeDirty();

        assertEquals(
                Set.of(
                        new TaughtRecipeTracker.ColonyKey("minecraft:overworld", 1),
                        new TaughtRecipeTracker.ColonyKey("minecraft:the_nether", 1)
                ),
                tracker.getTrackedColonies()
        );

        tracker.retainColonyModules("minecraft:overworld", 1, Set.of(keep));
        assertTrue(tracker.consumeDirty());
        assertEquals(1, tracker.getTrackedCountForColony("minecraft:overworld", 1));
        assertTrue(tracker.getTrackedTokens(demolished).isEmpty());
        assertEquals(1, tracker.getTrackedCountForColony("minecraft:the_nether", 1));

        tracker.clearColony("minecraft:overworld", 1);
        assertTrue(tracker.consumeDirty());
        assertEquals(0, tracker.getTrackedCountForColony("minecraft:overworld", 1));
        assertEquals(
                Set.of(new TaughtRecipeTracker.ColonyKey("minecraft:the_nether", 1)),
                tracker.getTrackedColonies()
        );
    }
}
