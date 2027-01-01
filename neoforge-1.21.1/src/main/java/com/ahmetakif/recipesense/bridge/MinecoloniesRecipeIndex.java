package com.ahmetakif.recipesense.bridge;

import com.ahmetakif.recipesense.api.ProgressionGate;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.engine.RecipeRanking;
import com.minecolonies.api.colony.buildings.modules.ICraftingBuildingModule;
import com.minecolonies.api.crafting.GenericRecipe;
import com.minecolonies.api.crafting.IGenericRecipe;
import com.minecolonies.api.crafting.IRecipeStorage;
import com.minecolonies.api.crafting.ItemStorage;
import com.minecolonies.api.crafting.ModCraftingTypes;
import com.minecolonies.api.crafting.RecipeStorage;
import com.minecolonies.api.crafting.registry.CraftingType;
import com.minecolonies.api.util.OptionalPredicate;
import com.minecolonies.core.colony.crafting.CustomRecipe;
import com.minecolonies.core.colony.crafting.CustomRecipeManager;
import com.minecolonies.core.colony.crafting.GenericRecipeUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class MinecoloniesRecipeIndex {
    private enum SourceType {
        SMALL_CRAFTING,
        LARGE_CRAFTING,
        SMELTING,
        STONECUTTING,
        SMITHING
    }

    public record PreparedCandidate(
            RecipeCandidate candidate,
            IGenericRecipe filteredGeneric,
            IRecipeStorage unregisteredStorage
    ) {
    }

    private record IndexedRecipe(
            SourceType sourceType,
            RecipeKind kind,
            IGenericRecipe genericRecipe,
            String outputItemId,
            Set<String> outputTags
    ) {
    }

    private RecipeManager cachedManager;
    private Map<String, List<IndexedRecipe>> byOutput = Map.of();

    public void invalidate() {
        cachedManager = null;
        byOutput = Map.of();
    }

    public static boolean supportsCraftingOrSmelting(ICraftingBuildingModule module) {
        return module.canLearn(ModCraftingTypes.SMALL_CRAFTING.get())
                || module.canLearn(ModCraftingTypes.LARGE_CRAFTING.get())
                || module.canLearn(ModCraftingTypes.SMELTING.get())
                || hasExtraCraftingType(module);
    }

    public List<PreparedCandidate> findCandidates(
            ServerLevel level,
            ICraftingBuildingModule module,
            String outputItemId
    ) {
        ensureIndexed(level);
        String normalizedOutput = ResourceIds.normalizeItemId(outputItemId);
        List<IndexedRecipe> indexed = byOutput.get(normalizedOutput);
        if (indexed == null || indexed.isEmpty()) {
            return List.of();
        }

        List<ProgressionGate> gates = resolveCustomProgressionGates(module, normalizedOutput);
        ProgressionGate primaryGate = gates.isEmpty() ? ProgressionGate.UNRESTRICTED : gates.get(0);
        OptionalPredicate<ItemStack> validator = module.getIngredientValidator();
        List<PreparedCandidate> results = new ArrayList<>();

        for (IndexedRecipe entry : indexed) {
            if (!supportsSourceType(module, entry.sourceType())) {
                continue;
            }
            try {
                IGenericRecipe filtered = validator != null
                        ? GenericRecipeUtils.filterInputs(entry.genericRecipe(), validator)
                        : entry.genericRecipe();
                List<ItemStorage> inputs = selectConcreteInputs(filtered, validator);
                if (inputs == null) {
                    continue;
                }

                ItemStack primaryOutput = filtered.getPrimaryOutput();
                if (primaryOutput == null || primaryOutput.isEmpty() || filtered.getRecipeId() == null) {
                    continue;
                }

                IRecipeStorage storage = RecipeStorage.builder()
                        .withInputs(inputs)
                        .withPrimaryOutput(primaryOutput.copy())
                        .withSecondaryOutputs(filtered.getAdditionalOutputs())
                        .withGridSize(filtered.getGridSize())
                        .withIntermediate(filtered.getIntermediate())
                        .withRecipeId(filtered.getRecipeId())
                        .withRequiredTool(filtered.getRequiredTool())
                        .build();

                RecipeCandidate candidate = new RecipeCandidate(
                        filtered.getRecipeId().toString(),
                        entry.outputItemId(),
                        primaryOutput.getCount(),
                        entry.kind(),
                        entry.outputTags(),
                        primaryGate.minBuildingLevel(),
                        primaryGate.maxBuildingLevel(),
                        primaryGate.requiredResearchIds(),
                        primaryGate.excludedResearchIds(),
                        gates.isEmpty() ? List.of(ProgressionGate.UNRESTRICTED) : gates
                );
                results.add(new PreparedCandidate(candidate, filtered, storage));
            } catch (RuntimeException ignored) {
            }
        }

        return RecipeRanking.rankCandidates(results, PreparedCandidate::candidate);
    }

    private void ensureIndexed(ServerLevel level) {
        RecipeManager manager = level.getRecipeManager();
        if (manager == cachedManager) {
            return;
        }
        Map<String, List<IndexedRecipe>> map = new HashMap<>();

        for (RecipeHolder<CraftingRecipe> holder : manager.getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            if (recipe.isSpecial()) {
                continue;
            }
            SourceType source = recipe.canCraftInDimensions(2, 2) ? SourceType.SMALL_CRAFTING : SourceType.LARGE_CRAFTING;
            addIndexed(map, level, holder, source, RecipeKind.CRAFTING);
        }
        for (RecipeHolder<SmeltingRecipe> holder : manager.getAllRecipesFor(RecipeType.SMELTING)) {
            if (holder.value().isSpecial()) {
                continue;
            }
            addIndexed(map, level, holder, SourceType.SMELTING, RecipeKind.SMELTING);
        }
        for (RecipeHolder<StonecutterRecipe> holder : manager.getAllRecipesFor(RecipeType.STONECUTTING)) {
            addIndexed(map, level, holder, SourceType.STONECUTTING, RecipeKind.CRAFTING);
        }
        for (RecipeHolder<SmithingRecipe> holder : manager.getAllRecipesFor(RecipeType.SMITHING)) {
            if (holder.value().isSpecial()) {
                continue;
            }
            addIndexed(map, level, holder, SourceType.SMITHING, RecipeKind.CRAFTING);
        }

        cachedManager = manager;
        byOutput = Map.copyOf(map);
    }

    private static <T extends Recipe<?>> void addIndexed(
            Map<String, List<IndexedRecipe>> map,
            ServerLevel level,
            RecipeHolder<T> holder,
            SourceType sourceType,
            RecipeKind kind
    ) {
        try {
            IGenericRecipe generic = GenericRecipe.of(holder, level);
            if (generic == null) {
                return;
            }
            ItemStack output = generic.getPrimaryOutput();
            if (output == null || output.isEmpty()) {
                return;
            }
            String outputId = BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
            Set<String> tags = output.getTags()
                    .map(tag -> tag.location().toString())
                    .collect(Collectors.toUnmodifiableSet());
            map.computeIfAbsent(outputId, ignored -> new ArrayList<>())
                    .add(new IndexedRecipe(sourceType, kind, generic, outputId, tags));
        } catch (RuntimeException ignored) {
        }
    }

    private static boolean supportsSourceType(ICraftingBuildingModule module, SourceType sourceType) {
        return switch (sourceType) {
            case SMALL_CRAFTING -> module.canLearn(ModCraftingTypes.SMALL_CRAFTING.get());
            case LARGE_CRAFTING -> module.canLearn(ModCraftingTypes.LARGE_CRAFTING.get());
            case SMELTING -> module.canLearn(ModCraftingTypes.SMELTING.get());
            case STONECUTTING, SMITHING -> hasExtraCraftingType(module);
        };
    }

    private static boolean hasExtraCraftingType(ICraftingBuildingModule module) {
        Set<CraftingType> supported = module.getSupportedCraftingTypes();
        if (supported == null || supported.isEmpty()) {
            return false;
        }
        CraftingType small = ModCraftingTypes.SMALL_CRAFTING.get();
        CraftingType large = ModCraftingTypes.LARGE_CRAFTING.get();
        CraftingType smelting = ModCraftingTypes.SMELTING.get();
        CraftingType brewing = ModCraftingTypes.BREWING.get();
        CraftingType cutter = ModCraftingTypes.ARCHITECTS_CUTTER.get();
        for (CraftingType type : supported) {
            if (type != null && type != small && type != large && type != smelting && type != brewing && type != cutter) {
                return true;
            }
        }
        return false;
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> PREFERRED_INGREDIENTS =
            net.minecraft.tags.TagKey.create(
                    net.minecraft.core.registries.Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("recipesense", "preferred_ingredients")
            );

    private static List<ItemStorage> selectConcreteInputs(
            IGenericRecipe generic,
            OptionalPredicate<ItemStack> validator
    ) {
        List<List<ItemStack>> rawSlots = generic.getInputs();
        if (rawSlots == null || rawSlots.isEmpty()) {
            return null;
        }
        List<ItemStorage> selected = new ArrayList<>(rawSlots.size());
        for (List<ItemStack> alternatives : rawSlots) {
            if (alternatives == null || alternatives.isEmpty()) {
                continue;
            }
            ItemStack chosen = ItemStack.EMPTY;
            ItemStack vanilla = ItemStack.EMPTY;
            ItemStack fallback = ItemStack.EMPTY;
            for (ItemStack candidate : alternatives) {
                if (candidate != null
                        && !candidate.isEmpty()
                        && (validator == null || !Optional.of(Boolean.FALSE).equals(validator.test(candidate)))) {
                    if (fallback.isEmpty()) {
                        fallback = candidate;
                    }
                    if (candidate.is(PREFERRED_INGREDIENTS)) {
                        chosen = candidate;
                        break;
                    }
                    String namespace = BuiltInRegistries.ITEM.getKey(candidate.getItem()).getNamespace();
                    if (vanilla.isEmpty() && "minecraft".equals(namespace)) {
                        vanilla = candidate;
                    }
                }
            }
            if (chosen.isEmpty()) {
                chosen = !vanilla.isEmpty() ? vanilla : fallback;
            }
            if (chosen.isEmpty()) {
                return null;
            }
            selected.add(new ItemStorage(chosen.copy()));
        }
        return selected.isEmpty() ? null : selected;
    }

    private static List<ProgressionGate> resolveCustomProgressionGates(ICraftingBuildingModule module, String outputItemId) {
        String customKey = module.getCustomRecipeKey();
        if (customKey == null || customKey.isBlank()) {
            return List.of();
        }
        Set<CustomRecipe> customRecipes = CustomRecipeManager.getInstance().getRecipes(customKey);
        if (customRecipes == null || customRecipes.isEmpty()) {
            return List.of();
        }

        List<ProgressionGate> gates = new ArrayList<>();
        for (CustomRecipe custom : customRecipes) {
            if (custom == null) {
                continue;
            }
            ItemStack customOut = custom.getPrimaryOutput();
            if (customOut == null || customOut.isEmpty()) {
                continue;
            }
            String customOutId = BuiltInRegistries.ITEM.getKey(customOut.getItem()).toString();
            if (!outputItemId.equals(customOutId)) {
                continue;
            }
            int minLevel = Math.max(0, custom.getMinBuildingLevel());
            int maxLevel = Math.max(minLevel, custom.getMaxBuildingLevel());
            Set<String> required = new HashSet<>();
            Set<ResourceLocation> reqIds = custom.getRequiredResearchIds();
            if (reqIds != null) {
                for (ResourceLocation id : reqIds) {
                    if (id != null) {
                        required.add(id.toString());
                    }
                }
            }
            Set<String> excluded = new HashSet<>();
            Set<ResourceLocation> excIds = custom.getExcludedResearchIds();
            if (excIds != null) {
                for (ResourceLocation id : excIds) {
                    if (id != null) {
                        excluded.add(id.toString());
                    }
                }
            }
            gates.add(new ProgressionGate(minLevel, maxLevel, required, excluded));
        }
        return List.copyOf(gates);
    }
}
