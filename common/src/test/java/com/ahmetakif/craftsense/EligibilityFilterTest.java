package com.ahmetakif.craftsense;

import com.ahmetakif.craftsense.api.RecipeCandidate;
import com.ahmetakif.craftsense.api.RecipeKind;
import com.ahmetakif.craftsense.api.SkipReason;
import com.ahmetakif.craftsense.config.CraftsenseConfigData;
import com.ahmetakif.craftsense.engine.EligibilityFilter;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class EligibilityFilterTest {
    private final EligibilityFilter filter = new EligibilityFilter();

    @Test
    void enforcesWhitelistAndBlacklists() {
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Test");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:blacksmith", 3, 10);

        RecipeCandidate sword = TestColonyFixtures.craftingRecipe("minecraft:iron_sword");
        RecipeCandidate axe = TestColonyFixtures.craftingRecipe("minecraft:iron_axe");
        RecipeCandidate modded = new RecipeCandidate(
                "create:brass_ingot",
                "create:brass_ingot",
                1,
                RecipeKind.CRAFTING,
                Set.of("forge:ingots/brass"),
                1,
                5,
                Set.of(),
                Set.of()
        );

        CraftsenseConfigData whitelistConfig = CraftsenseConfigData.builder()
                .itemWhitelist(Set.of("minecraft:iron_sword"))
                .build();
        assertEquals(Optional.empty(), filter.evaluate(colony, hut, sword, whitelistConfig));
        assertEquals(Optional.of(SkipReason.NOT_WHITELISTED), filter.evaluate(colony, hut, axe, whitelistConfig));

        CraftsenseConfigData itemBlacklistConfig = CraftsenseConfigData.builder()
                .itemWhitelist(Set.of("minecraft:iron_sword"))
                .itemBlacklist(Set.of("minecraft:iron_sword"))
                .build();
        assertEquals(Optional.of(SkipReason.ITEM_BLACKLISTED), filter.evaluate(colony, hut, sword, itemBlacklistConfig));

        CraftsenseConfigData modBlacklistConfig = CraftsenseConfigData.builder()
                .modBlacklist(Set.of("create"))
                .build();
        assertEquals(Optional.of(SkipReason.MOD_BLACKLISTED), filter.evaluate(colony, hut, modded, modBlacklistConfig));

        CraftsenseConfigData tagBlacklistConfig = CraftsenseConfigData.builder()
                .tagBlacklist(Set.of("#forge:ingots/brass"))
                .build();
        assertEquals(Optional.of(SkipReason.TAG_BLACKLISTED), filter.evaluate(colony, hut, modded, tagBlacklistConfig));

        CraftsenseConfigData noModdedConfig = CraftsenseConfigData.builder()
                .allowModdedRecipes(false)
                .build();
        assertEquals(Optional.of(SkipReason.MODDED_RECIPE_DISABLED), filter.evaluate(colony, hut, modded, noModdedConfig));
        assertEquals(Optional.empty(), filter.evaluate(colony, hut, sword, noModdedConfig));

        CraftsenseConfigData hutBlacklistConfig = CraftsenseConfigData.builder()
                .blacklistedHuts(Set.of("blacksmith"))
                .build();
        assertEquals(Optional.of(SkipReason.HUT_BLACKLISTED), filter.evaluate(colony, hut, sword, hutBlacklistConfig));
    }

    @Test
    void enforcesRecipeKindsBuildingLevelAndResearch() {
        TestColonyFixtures.FakeColonyBridge colony = new TestColonyFixtures.FakeColonyBridge(1, "Test");
        TestColonyFixtures.FakeCrafterHutView hut = colony.addHut("10,64,20", "crafting", "minecolonies:blacksmith", 2, 10);

        RecipeCandidate smelting = TestColonyFixtures.smeltingRecipe("minecraft:iron_ingot");
        CraftsenseConfigData noSmelting = CraftsenseConfigData.builder().teachSmelting(false).build();
        assertEquals(Optional.of(SkipReason.RECIPE_KIND_DISABLED), filter.evaluate(colony, hut, smelting, noSmelting));

        RecipeCandidate levelLocked = TestColonyFixtures.craftingRecipe("minecraft:diamond_sword", 3, 5, Set.of(), Set.of());
        assertEquals(Optional.of(SkipReason.BUILDING_LEVEL_LOCKED), filter.evaluate(colony, hut, levelLocked, CraftsenseConfigData.defaults()));

        RecipeCandidate researchLocked = TestColonyFixtures.craftingRecipe(
                "minecraft:shield",
                1,
                5,
                Set.of("minecolonies:combat/plate_armor"),
                Set.of("minecolonies:combat/deprecated")
        );
        assertEquals(Optional.of(SkipReason.RESEARCH_LOCKED), filter.evaluate(colony, hut, researchLocked, CraftsenseConfigData.defaults()));

        colony.completeResearch("minecolonies:combat/plate_armor");
        assertEquals(Optional.empty(), filter.evaluate(colony, hut, researchLocked, CraftsenseConfigData.defaults()));

        colony.completeResearch("minecolonies:combat/deprecated");
        assertEquals(Optional.of(SkipReason.RESEARCH_LOCKED), filter.evaluate(colony, hut, researchLocked, CraftsenseConfigData.defaults()));
    }
}
