package com.ahmetakif.recipesense.config;

import com.ahmetakif.recipesense.api.ConfigBridge;
import com.ahmetakif.recipesense.api.ResourceIds;
import com.ahmetakif.recipesense.api.TeachingMode;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

public record RecipeSenseConfigData(
        boolean enabled,
        TeachingMode teachingMode,
        int scanIntervalSeconds,
        boolean notifyPlayers,
        boolean debugLogging,
        int reservedFreeSlots,
        int maxAutoRecipesPerHut,
        boolean protectManualRecipes,
        int maxRecipesPerScan,
        boolean respectBuildingLevel,
        boolean respectResearch,
        boolean autoPruneUnused,
        boolean teachCrafting,
        boolean teachSmelting,
        boolean proactiveStaples,
        int minBuildingLevel,
        Set<String> whitelistedHuts,
        Set<String> blacklistedHuts,
        Map<String, List<String>> customStaples,
        boolean allowModdedRecipes,
        boolean avoidStorageUnpacking,
        Set<String> itemWhitelist,
        Set<String> itemBlacklist,
        Set<String> modBlacklist,
        Set<String> tagBlacklist,
        Set<String> recipeIdBlacklist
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
    public static final int DEFAULT_MAX_AUTO_RECIPES_PER_HUT = 0;
    public static final int MAX_AUTO_RECIPES_PER_HUT_LIMIT = 256;
    public static final boolean DEFAULT_PROTECT_MANUAL_RECIPES = true;
    public static final int DEFAULT_MAX_RECIPES_PER_SCAN = 3;
    public static final int MAX_RECIPES_PER_SCAN_LIMIT = 64;
    public static final boolean DEFAULT_RESPECT_BUILDING_LEVEL = true;
    public static final boolean DEFAULT_RESPECT_RESEARCH = true;
    public static final boolean DEFAULT_AUTO_PRUNE_UNUSED = false;
    public static final boolean DEFAULT_TEACH_CRAFTING = true;
    public static final boolean DEFAULT_TEACH_SMELTING = true;
    public static final boolean DEFAULT_PROACTIVE_STAPLES = true;
    public static final int DEFAULT_MIN_BUILDING_LEVEL = 1;
    public static final int MIN_BUILDING_LEVEL_LIMIT = 1;
    public static final int MAX_BUILDING_LEVEL_LIMIT = 5;
    public static final boolean DEFAULT_ALLOW_MODDED_RECIPES = true;
    public static final boolean DEFAULT_AVOID_STORAGE_UNPACKING = true;

    public RecipeSenseConfigData {
        teachingMode = teachingMode == null ? DEFAULT_TEACHING_MODE : teachingMode;
        scanIntervalSeconds = clamp(scanIntervalSeconds, MIN_SCAN_INTERVAL_SECONDS, MAX_SCAN_INTERVAL_SECONDS);
        reservedFreeSlots = clamp(reservedFreeSlots, 0, MAX_RESERVED_FREE_SLOTS);
        maxAutoRecipesPerHut = clamp(maxAutoRecipesPerHut, 0, MAX_AUTO_RECIPES_PER_HUT_LIMIT);
        maxRecipesPerScan = clamp(maxRecipesPerScan, 1, MAX_RECIPES_PER_SCAN_LIMIT);
        minBuildingLevel = clamp(minBuildingLevel, MIN_BUILDING_LEVEL_LIMIT, MAX_BUILDING_LEVEL_LIMIT);
        whitelistedHuts = normalizeSet(whitelistedHuts, ResourceIds::normalizeHutTypeId);
        blacklistedHuts = normalizeSet(blacklistedHuts, ResourceIds::normalizeHutTypeId);
        customStaples = normalizeStaples(customStaples);
        itemWhitelist = normalizeSet(itemWhitelist, ResourceIds::normalizeItemId);
        itemBlacklist = normalizeSet(itemBlacklist, ResourceIds::normalizeItemId);
        modBlacklist = normalizeSet(modBlacklist, ResourceIds::normalizeNamespace);
        tagBlacklist = normalizeSet(tagBlacklist, ResourceIds::normalizeTagId);
        recipeIdBlacklist = normalizeSet(recipeIdBlacklist, raw -> ResourceIds.normalizeId(raw, "minecraft"));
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
    public int getMaxAutoRecipesPerHut() {
        return maxAutoRecipesPerHut;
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
    public int getMinBuildingLevel() {
        return minBuildingLevel;
    }

    @Override
    public Set<String> getWhitelistedHuts() {
        return whitelistedHuts;
    }

    @Override
    public Set<String> getBlacklistedHuts() {
        return blacklistedHuts;
    }

    @Override
    public Map<String, List<String>> getCustomStaples() {
        return customStaples;
    }

    @Override
    public boolean isAllowModdedRecipes() {
        return allowModdedRecipes;
    }

    @Override
    public boolean isAvoidStorageUnpacking() {
        return avoidStorageUnpacking;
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

    @Override
    public Set<String> getRecipeIdBlacklist() {
        return recipeIdBlacklist;
    }

    public static Map<String, List<String>> parseCustomStaples(Collection<String> rawEntries) {
        if (rawEntries == null || rawEntries.isEmpty()) {
            return Map.of();
        }
        Map<String, Set<String>> parsed = new LinkedHashMap<>();
        for (String entry : rawEntries) {
            if (entry == null) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq >= entry.length() - 1) {
                continue;
            }
            String hutId = ResourceIds.normalizeHutTypeId(entry.substring(0, eq));
            if (hutId.isEmpty()) {
                continue;
            }
            String[] parts = entry.substring(eq + 1).split(",");
            for (String part : parts) {
                String itemId = ResourceIds.normalizeItemId(part);
                if (!itemId.isEmpty()) {
                    parsed.computeIfAbsent(hutId, ignored -> new LinkedHashSet<>()).add(itemId);
                }
            }
        }
        if (parsed.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> immutable = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : parsed.entrySet()) {
            immutable.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Map.copyOf(immutable);
    }

    private static Map<String, List<String>> normalizeStaples(Map<String, List<String>> raw) {
        if (raw == null || raw.isEmpty()) {
            return Map.of();
        }
        Map<String, List<String>> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : raw.entrySet()) {
            String hutId = ResourceIds.normalizeHutTypeId(entry.getKey());
            if (hutId.isEmpty() || entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            Set<String> items = new LinkedHashSet<>();
            for (String item : entry.getValue()) {
                String itemId = ResourceIds.normalizeItemId(item);
                if (!itemId.isEmpty()) {
                    items.add(itemId);
                }
            }
            if (!items.isEmpty()) {
                normalized.put(hutId, new ArrayList<>(items));
            }
        }
        Map<String, List<String>> immutable = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : normalized.entrySet()) {
            immutable.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Map.copyOf(immutable);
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
        private int maxAutoRecipesPerHut = DEFAULT_MAX_AUTO_RECIPES_PER_HUT;
        private boolean protectManualRecipes = DEFAULT_PROTECT_MANUAL_RECIPES;
        private int maxRecipesPerScan = DEFAULT_MAX_RECIPES_PER_SCAN;
        private boolean respectBuildingLevel = DEFAULT_RESPECT_BUILDING_LEVEL;
        private boolean respectResearch = DEFAULT_RESPECT_RESEARCH;
        private boolean autoPruneUnused = DEFAULT_AUTO_PRUNE_UNUSED;
        private boolean teachCrafting = DEFAULT_TEACH_CRAFTING;
        private boolean teachSmelting = DEFAULT_TEACH_SMELTING;
        private boolean proactiveStaples = DEFAULT_PROACTIVE_STAPLES;
        private int minBuildingLevel = DEFAULT_MIN_BUILDING_LEVEL;
        private Set<String> whitelistedHuts = Set.of();
        private Set<String> blacklistedHuts = Set.of();
        private Map<String, List<String>> customStaples = Map.of();
        private boolean allowModdedRecipes = DEFAULT_ALLOW_MODDED_RECIPES;
        private boolean avoidStorageUnpacking = DEFAULT_AVOID_STORAGE_UNPACKING;
        private Set<String> itemWhitelist = Set.of();
        private Set<String> itemBlacklist = Set.of();
        private Set<String> modBlacklist = Set.of();
        private Set<String> tagBlacklist = Set.of();
        private Set<String> recipeIdBlacklist = Set.of();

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

        public Builder maxAutoRecipesPerHut(int maxAutoRecipesPerHut) {
            this.maxAutoRecipesPerHut = maxAutoRecipesPerHut;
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

        public Builder minBuildingLevel(int minBuildingLevel) {
            this.minBuildingLevel = minBuildingLevel;
            return this;
        }

        public Builder whitelistedHuts(Collection<String> whitelistedHuts) {
            this.whitelistedHuts = whitelistedHuts == null ? Set.of() : new LinkedHashSet<>(whitelistedHuts);
            return this;
        }

        public Builder blacklistedHuts(Collection<String> blacklistedHuts) {
            this.blacklistedHuts = blacklistedHuts == null ? Set.of() : new LinkedHashSet<>(blacklistedHuts);
            return this;
        }

        public Builder customStaples(Map<String, List<String>> customStaples) {
            this.customStaples = customStaples == null ? Map.of() : new LinkedHashMap<>(customStaples);
            return this;
        }

        public Builder customStaplesEntries(Collection<String> rawEntries) {
            this.customStaples = parseCustomStaples(rawEntries);
            return this;
        }

        public Builder allowModdedRecipes(boolean allowModdedRecipes) {
            this.allowModdedRecipes = allowModdedRecipes;
            return this;
        }

        public Builder avoidStorageUnpacking(boolean avoidStorageUnpacking) {
            this.avoidStorageUnpacking = avoidStorageUnpacking;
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

        public Builder recipeIdBlacklist(Collection<String> recipeIdBlacklist) {
            this.recipeIdBlacklist = recipeIdBlacklist == null ? Set.of() : new LinkedHashSet<>(recipeIdBlacklist);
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
                    maxAutoRecipesPerHut,
                    protectManualRecipes,
                    maxRecipesPerScan,
                    respectBuildingLevel,
                    respectResearch,
                    autoPruneUnused,
                    teachCrafting,
                    teachSmelting,
                    proactiveStaples,
                    minBuildingLevel,
                    whitelistedHuts,
                    blacklistedHuts,
                    customStaples,
                    allowModdedRecipes,
                    avoidStorageUnpacking,
                    itemWhitelist,
                    itemBlacklist,
                    modBlacklist,
                    tagBlacklist,
                    recipeIdBlacklist
            );
        }
    }
}
