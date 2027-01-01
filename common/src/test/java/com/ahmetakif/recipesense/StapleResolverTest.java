package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.engine.StapleResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class StapleResolverTest {
    @Test
    void filtersOutKnownOutputsForDefaultStaples() {
        StapleResolver resolver = new StapleResolver();
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView baker = colony.addHut("0,64,0", "crafting", "minecolonies:baker", 2, 8);

        assertEquals(List.of("minecraft:bread"), resolver.resolveUntaughtStaples(baker, Set.of()));
        assertTrue(resolver.resolveUntaughtStaples(baker, Set.of("minecraft:bread")).isEmpty());

        TestColonyFixtures.FakeCrafterHutView unknown = colony.addHut("5,64,0", "crafting", "example:custom_hut", 2, 8);
        assertTrue(resolver.resolveUntaughtStaples(unknown, Set.of()).isEmpty());
    }

    @Test
    void supportsCustomNormalizedStapleMap() {
        StapleResolver resolver = new StapleResolver(Map.of("custom_hut", List.of("stick", "minecraft:chest")));
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("0,64,0", "crafting", "minecolonies:custom_hut", 2, 8);
        hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:stick"));

        assertEquals(List.of("minecraft:chest"), resolver.resolveUntaughtStaples(hut, Set.of()));
    }
}
