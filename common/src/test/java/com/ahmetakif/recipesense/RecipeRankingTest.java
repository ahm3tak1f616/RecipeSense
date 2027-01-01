package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.engine.RecipeRanking;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class RecipeRankingTest {
    @Test
    void prefersSmeltingAndCanonicalVanillaOverUnpackingAndModded() {
        RecipeCandidate unpackBlock = new RecipeCandidate(
                "minecraft:iron_ingot_from_iron_block", "minecraft:iron_ingot", 9,
                RecipeKind.CRAFTING, Set.of(), 0, 5, Set.of(), Set.of()
        );
        RecipeCandidate unpackNuggets = new RecipeCandidate(
                "minecraft:iron_ingot_from_nuggets", "minecraft:iron_ingot", 1,
                RecipeKind.CRAFTING, Set.of(), 0, 5, Set.of(), Set.of()
        );
        RecipeCandidate modded = new RecipeCandidate(
                "modded:iron_ingot", "minecraft:iron_ingot", 1,
                RecipeKind.SMELTING, Set.of(), 0, 5, Set.of(), Set.of()
        );
        RecipeCandidate vanillaSmelt = new RecipeCandidate(
                "minecraft:iron_ingot_from_smelting_raw_iron", "minecraft:iron_ingot", 1,
                RecipeKind.SMELTING, Set.of(), 0, 5, Set.of(), Set.of()
        );

        List<RecipeCandidate> ranked = RecipeRanking.rankCandidates(
                List.of(unpackBlock, unpackNuggets, modded, vanillaSmelt)
        );
        assertEquals(
                List.of(
                        "minecraft:iron_ingot_from_smelting_raw_iron",
                        "modded:iron_ingot",
                        "minecraft:iron_ingot_from_iron_block",
                        "minecraft:iron_ingot_from_nuggets"
                ),
                ranked.stream().map(RecipeCandidate::recipeId).toList()
        );
    }

    @Test
    void ranksDemandAlternativesWithVanillaFirst() {
        assertEquals(
                List.of("minecraft:oak_planks", "minecolonies:cactus_plank", "create:andesite_planks"),
                RecipeRanking.rankDemandAlternatives(
                        List.of("create:andesite_planks", "minecolonies:cactus_plank", "oak_planks")
                )
        );
    }
}
