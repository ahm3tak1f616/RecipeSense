package com.ahmetakif.recipesense.config;

import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.api.TeachingMode;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.UnaryOperator;

public record RecipeSenseConfigData(
        boolean enabled,
        TeachingMode teachingMode,
        int scanIntervalSeconds,
        boolean notifyPlayers,
        boolean debugLogging,
        int reservedFreeSlots,
        boolean protectManualRecipes,
        int maxRecipesPerScan,
        boolean respectBuildingLevel,
        boolean respectResearch,
        boolean autoPruneUnused,
        boolean teachCrafting,
        boolean teachSmelting,
        boolean proactiveStaples,
        Set<String> blacklistedHuts,
        boolean allowModdedRecipes,
        Set<String> itemWhitelist,
        Set<String> itemBlacklist,
        Set<String> modBlacklist,
        Set<String> tagBlacklist
) implements ConfigBridge {
    public static final boolean DEFAULT_ENABLED = true;
    public static final TeachingMode DEFAULT_TEACHING_MODE = TeachingMode.DEMAND_DRIVEN;
    public static final int DEFAULT_SCAN_INTERVAL_SECONDS = 10;
    public static final int MIN_SCAN_INTERVAL_SECONDS = 1;
    public static final int MAX_SCAN_INTERVAL_SECONDS = 300;
    public static final boolean DEFAULT_NOTIFY_PLAYERS = true;
    public static final boolean DEFAULT_DEBUG_LOGGING = false;
    public static final int DEFAULT_RESERVED_FREE_SLOTS = 2;
    public static final int MAX_RESERVED_FREE_SLOTS = 64;
    public static final boolean DEFAULT_PROTECT_MANUAL_RECIPES = true;
    public static final int DEFAULT_MAX_RECIPES_PER_SCAN = 3;
    public static final int MAX_RECIPES_PER_SCAN_LIMIT = 64;
    public static final boolean DEFAULT_RESPECT_BUILDING_LEVEL = true;
    public static final boolean DEFAULT_RESPECT_RESEARCH = true;
    public static final boolean DEFAULT_AUTO_PRUNE_UNUSED = false;
    public static final boolean DEFAULT_TEACH_CRAFTING = true;
    public static final boolean DEFAULT_TEACH_SMELTING = true;
    public static final boolean DEFAULT_PROACTIVE_STAPLES = true;
    public static final boolean DEFAULT_ALLOW_MODDED_RECIPES = true;

    public RecipeSenseConfigData {
        teachingMode = teachingMode == null ? DEFAULT_TEACHING_MODE : teachingMode;
        scanIntervalSeconds = clamp(scanIntervalSeconds, MIN_SCAN_INTERVAL_SECONDS, MAX_SCAN_INTERVAL_SECONDS);
        reservedFreeSlots = clamp(reservedFreeSlots, 0, MAX_RESERVED_FREE_SLOTS);
        maxRecipesPerScan = clamp(maxRecipesPerScan, 1, MAX_RECIPES_PER_SCAN_LIMIT);
        blacklistedHuts = normalizeSet(blacklistedHuts, ResourceIds::normalizeHutTypeId);
        itemWhitelist = normalizeSet(itemWhitelist, ResourceIds::normalizeItemId);
        itemBlacklist = normalizeSet(itemBlacklist, ResourceIds::normalizeItemId);
        modBlacklist = normalizeSet(modBlacklist, ResourceIds::normalizeNamespace);
        tagBlacklist = normalizeSet(tagBlacklist, ResourceIds::normalizeTagId);
    }

    public static RecipeSenseConfigData defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public TeachingMode getTeachingMode() {
        return teachingMode;
    }

    @Override
    public int getScanIntervalSeconds() {
        return scanIntervalSeconds;
    }

    @Override
    public boolean isNotifyPlayers() {
        return notifyPlayers;
    }

    @Override
    public boolean isDebugLogging() {
        return debugLogging;
    }

    @Override
    public int getReservedFreeSlots() {
        return reservedFreeSlots;
    }

    @Override
    public boolean isProtectManualRecipes() {
        return protectManualRecipes;
    }

    @Override
    public int getMaxRecipesPerScan() {
        return maxRecipesPerScan;
    }

    @Override
    public boolean isRespectBuildingLevel() {
        return respectBuildingLevel;
    }

    @Override
    public boolean isRespectResearch() {
        return respectResearch;
    }

    @Override
    public boolean isAutoPruneUnused() {
        return autoPruneUnused;
    }

    @Override
    public boolean isTeachCrafting() {
        return teachCrafting;
    }

    @Override
    public boolean isTeachSmelting() {
        return teachSmelting;
    }

    @Override
    public boolean isProactiveStaples() {
        return proactiveStaples;
    }

    @Override
    public Set<String> getBlacklistedHuts() {
        return blacklistedHuts;
    }

    @Override
    public boolean isAllowModdedRecipes() {
        return allowModdedRecipes;
    }

    @Override
    public Set<String> getItemWhitelist() {
        return itemWhitelist;
    }

    @Override
    public Set<String> getItemBlacklist() {
        return itemBlacklist;
    }

    @Override
    public Set<String> getModBlacklist() {
        return modBlacklist;
    }

    @Override
    public Set<String> getTagBlacklist() {
        return tagBlacklist;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static Set<String> normalizeSet(Collection<String> raw, UnaryOperator<String> normalizer) {
        if (raw == null || raw.isEmpty()) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String entry : raw) {
            String value = normalizer.apply(entry);
            if (!value.isEmpty()) {
                normalized.add(value);
            }
        }
        return Set.copyOf(normalized);
    }

    public static final class Builder {
        private boolean enabled = DEFAULT_ENABLED;
        private TeachingMode teachingMode = DEFAULT_TEACHING_MODE;
        private int scanIntervalSeconds = DEFAULT_SCAN_INTERVAL_SECONDS;
        private boolean notifyPlayers = DEFAULT_NOTIFY_PLAYERS;
        private boolean debugLogging = DEFAULT_DEBUG_LOGGING;
        private int reservedFreeSlots = DEFAULT_RESERVED_FREE_SLOTS;
        private boolean protectManualRecipes = DEFAULT_PROTECT_MANUAL_RECIPES;
        private int maxRecipesPerScan = DEFAULT_MAX_RECIPES_PER_SCAN;
        private boolean respectBuildingLevel = DEFAULT_RESPECT_BUILDING_LEVEL;
        private boolean respectResearch = DEFAULT_RESPECT_RESEARCH;
        private boolean autoPruneUnused = DEFAULT_AUTO_PRUNE_UNUSED;
        private boolean teachCrafting = DEFAULT_TEACH_CRAFTING;
        private boolean teachSmelting = DEFAULT_TEACH_SMELTING;
        private boolean proactiveStaples = DEFAULT_PROACTIVE_STAPLES;
        private Set<String> blacklistedHuts = Set.of();
        private boolean allowModdedRecipes = DEFAULT_ALLOW_MODDED_RECIPES;
        private Set<String> itemWhitelist = Set.of();
        private Set<String> itemBlacklist = Set.of();
        private Set<String> modBlacklist = Set.of();
        private Set<String> tagBlacklist = Set.of();

        private Builder() {
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder teachingMode(TeachingMode teachingMode) {
            this.teachingMode = teachingMode;
            return this;
        }

        public Builder scanIntervalSeconds(int scanIntervalSeconds) {
            this.scanIntervalSeconds = scanIntervalSeconds;
            return this;
        }

        public Builder notifyPlayers(boolean notifyPlayers) {
            this.notifyPlayers = notifyPlayers;
            return this;
        }

        public Builder debugLogging(boolean debugLogging) {
            this.debugLogging = debugLogging;
            return this;
        }

        public Builder reservedFreeSlots(int reservedFreeSlots) {
            this.reservedFreeSlots = reservedFreeSlots;
            return this;
        }

        public Builder protectManualRecipes(boolean protectManualRecipes) {
            this.protectManualRecipes = protectManualRecipes;
            return this;
        }

        public Builder maxRecipesPerScan(int maxRecipesPerScan) {
            this.maxRecipesPerScan = maxRecipesPerScan;
            return this;
        }

        public Builder respectBuildingLevel(boolean respectBuildingLevel) {
            this.respectBuildingLevel = respectBuildingLevel;
            return this;
        }

        public Builder respectResearch(boolean respectResearch) {
            this.respectResearch = respectResearch;
            return this;
        }

        public Builder autoPruneUnused(boolean autoPruneUnused) {
            this.autoPruneUnused = autoPruneUnused;
            return this;
        }

        public Builder teachCrafting(boolean teachCrafting) {
            this.teachCrafting = teachCrafting;
            return this;
        }

        public Builder teachSmelting(boolean teachSmelting) {
            this.teachSmelting = teachSmelting;
            return this;
        }

        public Builder proactiveStaples(boolean proactiveStaples) {
            this.proactiveStaples = proactiveStaples;
            return this;
        }

        public Builder blacklistedHuts(Collection<String> blacklistedHuts) {
            this.blacklistedHuts = blacklistedHuts == null ? Set.of() : new LinkedHashSet<>(blacklistedHuts);
            return this;
        }

        public Builder allowModdedRecipes(boolean allowModdedRecipes) {
            this.allowModdedRecipes = allowModdedRecipes;
            return this;
        }

        public Builder itemWhitelist(Collection<String> itemWhitelist) {
            this.itemWhitelist = itemWhitelist == null ? Set.of() : new LinkedHashSet<>(itemWhitelist);
            return this;
        }

        public Builder itemBlacklist(Collection<String> itemBlacklist) {
            this.itemBlacklist = itemBlacklist == null ? Set.of() : new LinkedHashSet<>(itemBlacklist);
            return this;
        }

        public Builder modBlacklist(Collection<String> modBlacklist) {
            this.modBlacklist = modBlacklist == null ? Set.of() : new LinkedHashSet<>(modBlacklist);
            return this;
        }

        public Builder tagBlacklist(Collection<String> tagBlacklist) {
            this.tagBlacklist = tagBlacklist == null ? Set.of() : new LinkedHashSet<>(tagBlacklist);
            return this;
        }

        public RecipeSenseConfigData build() {
            return new RecipeSenseConfigData(
                    enabled,
                    teachingMode,
                    scanIntervalSeconds,
                    notifyPlayers,
                    debugLogging,
                    reservedFreeSlots,
                    protectManualRecipes,
                    maxRecipesPerScan,
                    respectBuildingLevel,
                    respectResearch,
                    autoPruneUnused,
                    teachCrafting,
                    teachSmelting,
                    proactiveStaples,
                    blacklistedHuts,
                    allowModdedRecipes,
                    itemWhitelist,
                    itemBlacklist,
                    modBlacklist,
                    tagBlacklist
            );
        }
    }
}
