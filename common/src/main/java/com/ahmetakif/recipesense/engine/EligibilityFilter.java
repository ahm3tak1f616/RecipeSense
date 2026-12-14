package com.ahmetakif.recipesense.engine;

import com.ahmetakif.recipesense.api.ColonyBridge;
import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.CrafterHutView;
import com.ahmetakif.recipesense.api.RecipeCandidate;
import com.ahmetakif.recipesense.api.RecipeKind;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.api.SkipReason;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class EligibilityFilter {
    public boolean isHutBlacklisted(CrafterHutView hut, ConfigBridge config) {
        Objects.requireNonNull(hut, "hut must not be null");
        Objects.requireNonNull(config, "config must not be null");
        String hutType = ResourceIds.normalizeHutTypeId(hut.buildingTypeId());
        return config.getBlacklistedHuts().contains(hutType);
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

        if ((candidate.kind() == RecipeKind.CRAFTING && !config.isTeachCrafting())
                || (candidate.kind() == RecipeKind.SMELTING && !config.isTeachSmelting())) {
            return Optional.of(SkipReason.RECIPE_KIND_DISABLED);
        }

        String recipeNamespace = ResourceIds.namespaceOf(candidate.recipeId(), "minecraft");
        String outputItemId = ResourceIds.normalizeItemId(candidate.outputItemId());
        String outputNamespace = ResourceIds.namespaceOf(outputItemId, "minecraft");

        if (!config.isAllowModdedRecipes()
                && (!ResourceIds.isBuiltinNamespace(recipeNamespace) || !ResourceIds.isBuiltinNamespace(outputNamespace))) {
            return Optional.of(SkipReason.MODDED_RECIPE_DISABLED);
        }

        if (config.getItemBlacklist().contains(outputItemId)) {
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
        if (!itemWhitelist.isEmpty() && !itemWhitelist.contains(outputItemId)) {
            return Optional.of(SkipReason.NOT_WHITELISTED);
        }

        if (config.isRespectBuildingLevel()) {
            int level = hut.buildingLevel();
            if (level < candidate.minBuildingLevel() || level > candidate.maxBuildingLevel()) {
                return Optional.of(SkipReason.BUILDING_LEVEL_LOCKED);
            }
        }

        if (config.isRespectResearch()) {
            for (String required : candidate.requiredResearchIds()) {
                String normalized = ResourceIds.normalizeId(required, "minecolonies");
                if (!normalized.isEmpty() && !colony.hasCompletedResearch(normalized)) {
                    return Optional.of(SkipReason.RESEARCH_LOCKED);
                }
            }
            for (String excluded : candidate.excludedResearchIds()) {
                String normalized = ResourceIds.normalizeId(excluded, "minecolonies");
                if (!normalized.isEmpty() && colony.hasCompletedResearch(normalized)) {
                    return Optional.of(SkipReason.RESEARCH_LOCKED);
                }
            }
        }

        return Optional.empty();
    }
}
