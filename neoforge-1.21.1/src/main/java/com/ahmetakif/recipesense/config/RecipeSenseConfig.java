package com.ahmetakif.recipesense.config;

import com.ahmetakif.recipesense.api.TeachingMode;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

public final class RecipeSenseConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final General GENERAL = new General(BUILDER);
    public static final Balance BALANCE = new Balance(BUILDER);
    public static final Crafters CRAFTERS = new Crafters(BUILDER);
    public static final Filters FILTERS = new Filters(BUILDER);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private RecipeSenseConfig() {
    }

    public static RecipeSenseConfigData bake() {
        if (!SPEC.isLoaded()) {
            return RecipeSenseConfigData.defaults();
        }
        return RecipeSenseConfigData.builder()
                .enabled(GENERAL.enabled.get())
                .teachingMode(GENERAL.teachingMode.get())
                .scanIntervalSeconds(GENERAL.scanIntervalSeconds.get())
                .notifyPlayers(GENERAL.notifyPlayers.get())
                .debugLogging(GENERAL.debugLogging.get())
                .reservedFreeSlots(BALANCE.reservedFreeSlots.get())
                .maxAutoRecipesPerHut(BALANCE.maxAutoRecipesPerHut.get())
                .protectManualRecipes(BALANCE.protectManualRecipes.get())
                .maxRecipesPerScan(BALANCE.maxRecipesPerScan.get())
                .respectBuildingLevel(BALANCE.respectBuildingLevel.get())
                .respectResearch(BALANCE.respectResearch.get())
                .autoPruneUnused(BALANCE.autoPruneUnused.get())
                .teachCrafting(CRAFTERS.teachCrafting.get())
                .teachSmelting(CRAFTERS.teachSmelting.get())
                .proactiveStaples(CRAFTERS.proactiveStaples.get())
                .minBuildingLevel(CRAFTERS.minBuildingLevel.get())
                .whitelistedHuts(List.copyOf(CRAFTERS.whitelistedHuts.get()))
                .blacklistedHuts(List.copyOf(CRAFTERS.blacklistedHuts.get()))
                .customStaplesEntries(List.copyOf(CRAFTERS.customStaples.get()))
                .allowModdedRecipes(FILTERS.allowModdedRecipes.get())
                .avoidStorageUnpacking(FILTERS.avoidStorageUnpacking.get())
                .itemWhitelist(List.copyOf(FILTERS.itemWhitelist.get()))
                .itemBlacklist(List.copyOf(FILTERS.itemBlacklist.get()))
                .modBlacklist(List.copyOf(FILTERS.modBlacklist.get()))
                .tagBlacklist(List.copyOf(FILTERS.tagBlacklist.get()))
                .recipeIdBlacklist(List.copyOf(FILTERS.recipeIdBlacklist.get()))
                .build();
    }

    private static boolean isNonBlankString(Object value) {
        return value instanceof String text && !text.isBlank();
    }

    public static final class General {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.EnumValue<TeachingMode> teachingMode;
        public final ModConfigSpec.IntValue scanIntervalSeconds;
        public final ModConfigSpec.BooleanValue notifyPlayers;
        public final ModConfigSpec.BooleanValue debugLogging;

        private General(ModConfigSpec.Builder builder) {
            builder.comment("General RecipeSense settings").push("general");

            enabled = builder
                    .comment("Enable or disable automatic recipe teaching.")
                    .define("enabled", RecipeSenseConfigData.DEFAULT_ENABLED);

            teachingMode = builder
                    .comment("Teaching mode: DEMAND_DRIVEN, PROACTIVE, or MANUAL_ONLY.")
                    .defineEnum("teaching_mode", RecipeSenseConfigData.DEFAULT_TEACHING_MODE);

            scanIntervalSeconds = builder
                    .comment("Interval in seconds between automatic colony scans.")
                    .defineInRange(
                            "scan_interval_seconds",
                            RecipeSenseConfigData.DEFAULT_SCAN_INTERVAL_SECONDS,
                            RecipeSenseConfigData.MIN_SCAN_INTERVAL_SECONDS,
                            RecipeSenseConfigData.MAX_SCAN_INTERVAL_SECONDS
                    );

            notifyPlayers = builder
                    .comment("Notify colony members in chat when RecipeSense teaches new recipes.")
                    .define("notify_players", RecipeSenseConfigData.DEFAULT_NOTIFY_PLAYERS);

            debugLogging = builder
                    .comment("Log scan, sync, and clear summaries to latest.log.")
                    .define("debug_logging", RecipeSenseConfigData.DEFAULT_DEBUG_LOGGING);

            builder.pop();
        }
    }

    public static final class Balance {
        public final ModConfigSpec.IntValue reservedFreeSlots;
        public final ModConfigSpec.IntValue maxAutoRecipesPerHut;
        public final ModConfigSpec.BooleanValue protectManualRecipes;
        public final ModConfigSpec.IntValue maxRecipesPerScan;
        public final ModConfigSpec.BooleanValue respectBuildingLevel;
        public final ModConfigSpec.BooleanValue respectResearch;
        public final ModConfigSpec.BooleanValue autoPruneUnused;

        private Balance(ModConfigSpec.Builder builder) {
            builder.comment("Slot budget, rate-limiting, and progression rules").push("balance");

            reservedFreeSlots = builder
                    .comment("Minimum number of recipe slots kept free for manual player recipes.")
                    .defineInRange(
                            "reserved_free_slots",
                            RecipeSenseConfigData.DEFAULT_RESERVED_FREE_SLOTS,
                            0,
                            RecipeSenseConfigData.MAX_RESERVED_FREE_SLOTS
                    );

            maxAutoRecipesPerHut = builder
                    .comment("Maximum number of RecipeSense-taught recipes per hut module (0 = unlimited).")
                    .defineInRange(
                            "max_auto_recipes_per_hut",
                            RecipeSenseConfigData.DEFAULT_MAX_AUTO_RECIPES_PER_HUT,
                            0,
                            RecipeSenseConfigData.MAX_AUTO_RECIPES_PER_HUT_LIMIT
                    );

            protectManualRecipes = builder
                    .comment("Keep manually taught recipes untouched when auto_prune_unused reclaims slots.")
                    .define("protect_manual_recipes", RecipeSenseConfigData.DEFAULT_PROTECT_MANUAL_RECIPES);

            maxRecipesPerScan = builder
                    .comment("Maximum recipes RecipeSense can teach in a single scan.")
                    .defineInRange(
                            "max_recipes_per_scan",
                            RecipeSenseConfigData.DEFAULT_MAX_RECIPES_PER_SCAN,
                            1,
                            RecipeSenseConfigData.MAX_RECIPES_PER_SCAN_LIMIT
                    );

            respectBuildingLevel = builder
                    .comment("Require the hut level to satisfy recipe building-level limits.")
                    .define("respect_building_level", RecipeSenseConfigData.DEFAULT_RESPECT_BUILDING_LEVEL);

            respectResearch = builder
                    .comment("Require completed University research before teaching research-locked recipes.")
                    .define("respect_research", RecipeSenseConfigData.DEFAULT_RESPECT_RESEARCH);

            autoPruneUnused = builder
                    .comment("Evict unused recipes when a hut reaches its slot budget and new demand arrives.")
                    .define("auto_prune_unused", RecipeSenseConfigData.DEFAULT_AUTO_PRUNE_UNUSED);

            builder.pop();
        }
    }

    public static final class Crafters {
        public final ModConfigSpec.BooleanValue teachCrafting;
        public final ModConfigSpec.BooleanValue teachSmelting;
        public final ModConfigSpec.BooleanValue proactiveStaples;
        public final ModConfigSpec.IntValue minBuildingLevel;
        public final ModConfigSpec.ConfigValue<List<? extends String>> whitelistedHuts;
        public final ModConfigSpec.ConfigValue<List<? extends String>> blacklistedHuts;
        public final ModConfigSpec.ConfigValue<List<? extends String>> customStaples;

        private Crafters(ModConfigSpec.Builder builder) {
            builder.comment("Crafter module types and building exclusions").push("crafters");

            teachCrafting = builder
                    .comment("Allow teaching crafting-grid recipes.")
                    .define("teach_crafting", RecipeSenseConfigData.DEFAULT_TEACH_CRAFTING);

            teachSmelting = builder
                    .comment("Allow teaching smelting recipes.")
                    .define("teach_smelting", RecipeSenseConfigData.DEFAULT_TEACH_SMELTING);

            proactiveStaples = builder
                    .comment("Teach baseline hut staples in PROACTIVE mode.")
                    .define("proactive_staples", RecipeSenseConfigData.DEFAULT_PROACTIVE_STAPLES);

            minBuildingLevel = builder
                    .comment("Minimum building level before RecipeSense teaches recipes to a hut (1-5).")
                    .defineInRange(
                            "min_building_level",
                            RecipeSenseConfigData.DEFAULT_MIN_BUILDING_LEVEL,
                            RecipeSenseConfigData.MIN_BUILDING_LEVEL_LIMIT,
                            RecipeSenseConfigData.MAX_BUILDING_LEVEL_LIMIT
                    );

            whitelistedHuts = builder
                    .comment("If non-empty, only these MineColonies building IDs are managed (e.g., [\"minecolonies:sawmill\"]).")
                    .defineListAllowEmpty("whitelisted_huts", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            blacklistedHuts = builder
                    .comment("MineColonies building IDs excluded from automatic teaching (e.g., [\"minecolonies:blacksmith\"]).")
                    .defineListAllowEmpty("blacklisted_huts", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            customStaples = builder
                    .comment("Custom proactive staples per hut as \"hut_id=item1,item2\" entries (e.g., [\"minecolonies:sawmill=minecraft:oak_fence\"]).")
                    .defineListAllowEmpty("custom_staples", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            builder.pop();
        }
    }

    public static final class Filters {
        public final ModConfigSpec.BooleanValue allowModdedRecipes;
        public final ModConfigSpec.BooleanValue avoidStorageUnpacking;
        public final ModConfigSpec.ConfigValue<List<? extends String>> itemWhitelist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> itemBlacklist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> modBlacklist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> tagBlacklist;
        public final ModConfigSpec.ConfigValue<List<? extends String>> recipeIdBlacklist;

        private Filters(ModConfigSpec.Builder builder) {
            builder.comment("Item, mod, and tag filters").push("filters");

            allowModdedRecipes = builder
                    .comment("Allow teaching recipes from mods other than Minecraft and MineColonies.")
                    .define("allow_modded_recipes", RecipeSenseConfigData.DEFAULT_ALLOW_MODDED_RECIPES);

            avoidStorageUnpacking = builder
                    .comment("Skip reversible storage-block and nugget unpacking crafting recipes (e.g., iron_block -> 9 iron_ingot).")
                    .define("avoid_storage_unpacking", RecipeSenseConfigData.DEFAULT_AVOID_STORAGE_UNPACKING);

            itemWhitelist = builder
                    .comment("If non-empty, only output item IDs in this list can be taught.")
                    .defineListAllowEmpty("item_whitelist", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            itemBlacklist = builder
                    .comment("Output item IDs never taught by RecipeSense.")
                    .defineListAllowEmpty("item_blacklist", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            modBlacklist = builder
                    .comment("Mod namespaces excluded from teaching (e.g., [\"create\"]).")
                    .defineListAllowEmpty("mod_blacklist", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            tagBlacklist = builder
                    .comment("Output item tags excluded from teaching (e.g., [\"#c:ingots/brass\"]).")
                    .defineListAllowEmpty("tag_blacklist", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            recipeIdBlacklist = builder
                    .comment("Specific recipe IDs excluded from teaching without blocking the output item.")
                    .defineListAllowEmpty("recipe_id_blacklist", List.of(), () -> "", RecipeSenseConfig::isNonBlankString);

            builder.pop();
        }
    }
}
