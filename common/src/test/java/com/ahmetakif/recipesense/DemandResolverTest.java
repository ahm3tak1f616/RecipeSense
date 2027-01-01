package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.engine.DemandResolver;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class DemandResolverTest {
    private final DemandResolver resolver = new DemandResolver();

    @Test
    void treatsChoiceGroupAsSatisfiedWhenAnyAlternativeIsKnown() {
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 8);
        hut.seedManualRecipe(TestColonyFixtures.craftingRecipe("minecraft:oak_planks"));

        colony.addOpenDemandGroup(Set.of("modded:fancy_planks", "minecraft:oak_planks", "minecraft:spruce_planks"));
        colony.addOpenDemandGroup(Set.of("modded:custom_stick", "minecraft:stick"));

        List<List<String>> groups = resolver.resolveOpenDemandGroups(colony, colony.getCrafterHuts());
        assertEquals(1, groups.size());
        assertEquals(List.of("minecraft:stick", "modded:custom_stick"), groups.get(0));
        assertEquals(List.of("minecraft:stick"), resolver.resolveOpenDemand(colony, colony.getCrafterHuts()));
    }

    @Test
    void deduplicatesIdenticalGroupsAndSkipsBlanks() {
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Alpha");
        colony.addHut("10,64,20", "crafting", "minecolonies:sawmill", 2, 8);
        colony.addOpenDemandGroup(Set.of("minecraft:stick"));
        colony.addOpenDemandGroup(Set.of("stick"));
        colony.addOpenDemandGroup(Set.of("  "));

        assertEquals(List.of(List.of("minecraft:stick")), resolver.resolveOpenDemandGroups(colony, colony.getCrafterHuts()));
        assertTrue(resolver.resolveOpenDemandGroups(
                new TestColonyFixtures.FakeColonyBridge(2, "Empty"),
                List.of()
        ).isEmpty());
    }
}
