package com.ahmetakif.recipesense.api;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface CrafterHutView {
    String dimensionId();

    int colonyId();

    String buildingKey();

    String moduleKey();

    String buildingTypeId();

    String displayName();

    int buildingLevel();

    int maxRecipes();

    List<UUID> currentRecipes();

    Map<UUID, String> currentRecipeOutputs();

    default Set<String> currentOutputItemIds() {
        return Set.copyOf(currentRecipeOutputs().values());
    }

    Set<String> currentRecipeIds();

    default HutModuleKey key() {
        return new HutModuleKey(dimensionId(), colonyId(), buildingKey(), moduleKey());
    }

    boolean holdsRecipe(UUID recipeToken);

    boolean isRecipeCompatible(RecipeCandidate candidate);

    UUID registerRecipeToken(RecipeCandidate candidate);

    boolean canRecipeBeAdded(UUID recipeToken);

    boolean addRecipe(UUID recipeToken);

    boolean removeRecipe(UUID recipeToken);
}
