package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.ProgressionGate;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.api.SkipReason;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class EligibilityFilter {
    public static final String TAG_BLACKLISTED_OUTPUTS = "recipesense:blacklisted_outputs";
    public static final String TAG_WHITELISTED_OUTPUTS = "recipesense:whitelisted_outputs";

    public boolean isHutBlacklisted(CrafterHutView hut, ConfigBridge config) {
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(config, "config must not be null");
        String hutType = ResourceIds.normalizeHutTypeId(hut.buildingTypeId());
        return config.getBlacklistedHuts().contains(hutType);
    }

    public boolean isHutNotWhitelisted(CrafterHutView hut, ConfigBridge config) {
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(config, "config must not be null");
        Set<String> whitelist = config.getWhitelistedHuts();
        if (whitelist.isEmpty()) {
            return false;
        }
        String hutType = ResourceIds.normalizeHutTypeId(hut.buildingTypeId());
        return !whitelist.contains(hutType);
    }

    public boolean isHutAllowed(CrafterHutView hut, ConfigBridge config) {
        return !isHutBlacklisted(hut, config) && !isHutNotWhitelisted(hut, config);
    }

    public Optional<SkipReason> evaluate(
            ColonyBridge colony,
            CrafterHutView hut,
            RecipeCandidate candidate,
            ConfigBridge config
    ) {
        Objects.requireNonNull(colony, "colony must not be null");
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(candidate, "candidate must not be null");
        Objects.requireNonNull(config, "config must not be null");

        if (isHutBlacklisted(hut, config)) {
            return Optional.of(SkipReason.HUT_BLACKLISTED);
        }

        if (isHutNotWhitelisted(hut, config)) {
            return Optional.of(SkipReason.HUT_NOT_WHITELISTED);
        }

        if (hut.buildingLevel() < config.getMinBuildingLevel()) {
            return Optional.of(SkipReason.BUILDING_LEVEL_LOCKED);
        }

        if ((candidate.kind() == RecipeKind.CRAFTING && !config.isTeachCrafting())
                || (candidate.kind() == RecipeKind.SMELTING && !config.isTeachSmelting())) {
            return Optional.of(SkipReason.RECIPE_KIND_DISABLED);
        }

        String normalizedRecipeId = ResourceIds.normalizeId(candidate.recipeId(), "minecraft");
        if (config.getRecipeIdBlacklist().contains(normalizedRecipeId)) {
            return Optional.of(SkipReason.RECIPE_BLACKLISTED);
        }

        if (config.isAvoidStorageUnpacking() && RecipeRanking.isUnpackingOrCompactConversion(candidate)) {
            return Optional.of(SkipReason.STORAGE_UNPACKING_DISABLED);
        }

        String recipeNamespace = ResourceIds.namespaceOf(candidate.recipeId(), "minecraft");
        String outputItemId = ResourceIds.normalizeItemId(candidate.outputItemId());
        String outputNamespace = ResourceIds.namespaceOf(outputItemId, "minecraft");

        if (!config.isAllowModdedRecipes()
                && (!ResourceIds.isBuiltinNamespace(recipeNamespace) || !ResourceIds.isBuiltinNamespace(outputNamespace))) {
            return Optional.of(SkipReason.MODDED_RECIPE_DISABLED);
        }

        if (config.getItemBlacklist().contains(outputItemId)
                || hasOutputTag(candidate, TAG_BLACKLISTED_OUTPUTS)) {
            return Optional.of(SkipReason.ITEM_BLACKLISTED);
        }

        Set<String> modBlacklist = config.getModBlacklist();
        if (modBlacklist.contains(outputNamespace) || modBlacklist.contains(recipeNamespace)) {
            return Optional.of(SkipReason.MOD_BLACKLISTED);
        }

        Set<String> tagBlacklist = config.getTagBlacklist();
        if (!tagBlacklist.isEmpty()) {
            for (String tag : candidate.outputItemTags()) {
                if (tagBlacklist.contains(ResourceIds.normalizeTagId(tag))) {
                    return Optional.of(SkipReason.TAG_BLACKLISTED);
                }
            }
        }

        Set<String> itemWhitelist = config.getItemWhitelist();
        boolean datapackWhitelistActive = colony.hasDatapackOutputWhitelist();
        if (!itemWhitelist.isEmpty() || datapackWhitelistActive) {
            boolean inConfig = itemWhitelist.contains(outputItemId);
            boolean inDatapack = hasOutputTag(candidate, TAG_WHITELISTED_OUTPUTS);
            if (!inConfig && !inDatapack) {
                return Optional.of(SkipReason.NOT_WHITELISTED);
            }
        }

        if (config.isRespectBuildingLevel() || config.isRespectResearch()) {
            return evaluateGates(colony, hut, candidate.effectiveGates(), config);
        }

        return Optional.empty();
    }

    private static boolean hasOutputTag(RecipeCandidate candidate, String normalizedTag) {
        for (String tag : candidate.outputItemTags()) {
            if (normalizedTag.equals(ResourceIds.normalizeTagId(tag))) {
                return true;
            }
        }
        return false;
    }

    private static Optional<SkipReason> evaluateGates(
            ColonyBridge colony,
            CrafterHutView hut,
            List<ProgressionGate> gates,
            ConfigBridge config
    ) {
        if (gates.isEmpty()) {
            return Optional.empty();
        }
        if (gates.size() == 1) {
            ProgressionGate gate = gates.get(0);
            if (!satisfiesLevel(hut, gate, config)) {
                return Optional.of(SkipReason.BUILDING_LEVEL_LOCKED);
            }
            if (!satisfiesResearch(colony, gate, config)) {
                return Optional.of(SkipReason.RESEARCH_LOCKED);
            }
            return Optional.empty();
        }

        boolean anyLevelOnlyFailure = false;
        boolean anyResearchFailure = false;
        for (ProgressionGate gate : gates) {
            boolean levelOk = satisfiesLevel(hut, gate, config);
            boolean researchOk = satisfiesResearch(colony, gate, config);
            if (levelOk && researchOk) {
                return Optional.empty();
            }
            if (!levelOk && researchOk) {
                anyLevelOnlyFailure = true;
            }
            if (!researchOk) {
                anyResearchFailure = true;
            }
        }
        if (anyLevelOnlyFailure) {
            return Optional.of(SkipReason.BUILDING_LEVEL_LOCKED);
        }
        if (anyResearchFailure) {
            return Optional.of(SkipReason.RESEARCH_LOCKED);
        }
        return Optional.of(SkipReason.BUILDING_LEVEL_LOCKED);
    }

    private static boolean satisfiesLevel(CrafterHutView hut, ProgressionGate gate, ConfigBridge config) {
        if (!config.isRespectBuildingLevel()) {
            return true;
        }
        int level = hut.buildingLevel();
        return level >= gate.minBuildingLevel() && level <= gate.maxBuildingLevel();
    }

    private static boolean satisfiesResearch(ColonyBridge colony, ProgressionGate gate, ConfigBridge config) {
        if (!config.isRespectResearch()) {
            return true;
        }
        for (String required : gate.requiredResearchIds()) {
            String normalized = ResourceIds.normalizeId(required, "minecolonies");
            if (!normalized.isEmpty() && !colony.hasCompletedResearch(normalized)) {
                return false;
            }
        }
        for (String excluded : gate.excludedResearchIds()) {
            String normalized = ResourceIds.normalizeId(excluded, "minecolonies");
            if (!normalized.isEmpty() && colony.hasCompletedResearch(normalized)) {
                return false;
            }
        }
        return true;
    }
}
