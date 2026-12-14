package com.ahmetakif.recipesense.bridge;

import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.IBuilding;
import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import com.minecolonies.api.colony.requestsystem.token.IToken;
import com.minecolonies.api.colony.requestsystem.token.StandardToken;
import com.minecolonies.api.crafting.IRecipeManager;
import com.minecolonies.api.crafting.IRecipeStorage;
import com.minecolonies.api.research.util.ResearchConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MinecoloniesCrafterHutView implements CrafterHutView {
    private final ServerLevel level;
    private final IColony colony;
    private final IBuilding building;
    private final ICraftingBuildingModule module;
    private final MinecoloniesRecipeIndex recipeIndex;
    private final Map<String, MinecoloniesRecipeIndex.PreparedCandidate> preparedByRecipeId = new HashMap<>();

    public MinecoloniesCrafterHutView(
            ServerLevel level,
            IColony colony,
            IBuilding building,
            ICraftingBuildingModule module,
            MinecoloniesRecipeIndex recipeIndex
    ) {
        this.level = level;
        this.colony = colony;
        this.building = building;
        this.module = module;
        this.recipeIndex = recipeIndex;
    }

    public List<RecipeCandidate> prepareCandidates(String outputItemId) {
        List<MinecoloniesRecipeIndex.PreparedCandidate> prepared = recipeIndex.findCandidates(level, module, outputItemId);
        if (prepared.isEmpty()) {
            return List.of();
        }
        List<RecipeCandidate> candidates = new ArrayList<>(prepared.size());
        for (MinecoloniesRecipeIndex.PreparedCandidate entry : prepared) {
            preparedByRecipeId.put(entry.candidate().recipeId(), entry);
            candidates.add(entry.candidate());
        }
        return List.copyOf(candidates);
    }

    @Override
    public String dimensionId() {
        return colony.getDimension().location().toString();
    }

    @Override
    public int colonyId() {
        return colony.getID();
    }

    @Override
    public String buildingKey() {
        BlockPos pos = building.getPosition();
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    @Override
    public String moduleKey() {
        BuildingEntry.ModuleProducer<?, ?> producer = module.getProducer();
        return producer != null && producer.key != null && !producer.key.isBlank()
                ? producer.key
                : "crafting";
    }

    @Override
    public String buildingTypeId() {
        BuildingEntry entry = building.getBuildingType();
        if (entry != null && entry.getRegistryName() != null) {
            return entry.getRegistryName().toString();
        }
        return "minecolonies:unknown";
    }

    @Override
    public String displayName() {
        String custom = building.getCustomName();
        if (custom != null && !custom.isBlank()) {
            return custom;
        }
        String display = building.getBuildingDisplayName();
        return display != null && !display.isBlank() ? display : buildingTypeId();
    }

    @Override
    public int buildingLevel() {
        return building.getBuildingLevel();
    }

    // AbstractCraftingBuildingModule#getMaxRecipes() is protected; matches MineColonies' slot formula.
    @Override
    public int maxRecipes() {
        double researchBonus = 0.0;
        var researchManager = colony.getResearchManager();
        if (researchManager != null && researchManager.getResearchEffects() != null) {
            researchBonus = researchManager.getResearchEffects().getEffectStrength(ResearchConstants.RECIPES);
        }
        double multiplier = (1.0 + researchBonus) * (module.canLearnManyRecipes() ? 5.0 : 1.0);
        return (int) (Math.pow(2.0, building.getBuildingLevel()) * multiplier);
    }

    @Override
    public List<UUID> currentRecipes() {
        List<IToken<?>> tokens = module.getRecipes();
        if (tokens == null || tokens.isEmpty()) {
            return List.of();
        }
        List<UUID> result = new ArrayList<>(tokens.size());
        for (IToken<?> token : tokens) {
            if (token != null && token.getIdentifier() instanceof UUID id) {
                result.add(id);
            }
        }
        return List.copyOf(result);
    }

    @Override
    public Map<UUID, String> currentRecipeOutputs() {
        List<IToken<?>> tokens = module.getRecipes();
        if (tokens == null || tokens.isEmpty()) {
            return Map.of();
        }
        IRecipeManager recipeManager = IColonyManager.getInstance().getRecipeManager();
        if (recipeManager == null) {
            return Map.of();
        }
        Map<UUID, String> outputs = new LinkedHashMap<>();
        for (IToken<?> token : tokens) {
            if (token == null || !(token.getIdentifier() instanceof UUID id)) {
                continue;
            }
            IRecipeStorage storage = recipeManager.getRecipe(token);
            if (storage == null) {
                continue;
            }
            ItemStack primary = storage.getPrimaryOutput();
            if (primary != null && !primary.isEmpty()) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(primary.getItem());
                if (key != null) {
                    outputs.put(id, key.toString());
                }
            }
        }
        return Collections.unmodifiableMap(outputs);
    }

    @Override
    public Set<String> currentRecipeIds() {
        List<IToken<?>> tokens = module.getRecipes();
        if (tokens == null || tokens.isEmpty()) {
            return Set.of();
        }
        IRecipeManager recipeManager = IColonyManager.getInstance().getRecipeManager();
        if (recipeManager == null) {
            return Set.of();
        }
        Set<String> ids = new HashSet<>();
        for (IToken<?> token : tokens) {
            if (token == null) {
                continue;
            }
            IRecipeStorage storage = recipeManager.getRecipe(token);
            if (storage != null && storage.getRecipeSource() != null) {
                ids.add(storage.getRecipeSource().toString());
            }
        }
        return Set.copyOf(ids);
    }

    @Override
    public boolean holdsRecipe(UUID recipeToken) {
        return recipeToken != null && module.holdsRecipe(new StandardToken(recipeToken));
    }

    @Override
    public boolean isRecipeCompatible(RecipeCandidate candidate) {
        MinecoloniesRecipeIndex.PreparedCandidate prepared = preparedByRecipeId.get(candidate.recipeId());
        if (prepared == null) {
            return false;
        }
        try {
            return module.isRecipeCompatible(prepared.filteredGeneric());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    @Override
    public UUID registerRecipeToken(RecipeCandidate candidate) {
        MinecoloniesRecipeIndex.PreparedCandidate prepared = preparedByRecipeId.get(candidate.recipeId());
        if (prepared == null) {
            return null;
        }
        IToken<?> token = IColonyManager.getInstance().getRecipeManager().checkOrAddRecipe(prepared.unregisteredStorage());
        if (token != null && token.getIdentifier() instanceof UUID id) {
            return id;
        }
        return null;
    }

    @Override
    public boolean canRecipeBeAdded(UUID recipeToken) {
        return recipeToken != null && module.canRecipeBeAdded(new StandardToken(recipeToken));
    }

    @Override
    public boolean addRecipe(UUID recipeToken) {
        if (recipeToken == null) {
            return false;
        }
        boolean added = module.addRecipe(new StandardToken(recipeToken));
        if (added) {
            building.markDirty();
        }
        return added;
    }

    @Override
    public boolean removeRecipe(UUID recipeToken) {
        if (recipeToken == null) {
            return false;
        }
        IToken<?> token = new StandardToken(recipeToken);
        if (!module.holdsRecipe(token)) {
            return false;
        }
        module.removeRecipe(token);
        building.markDirty();
        return true;
    }
}
