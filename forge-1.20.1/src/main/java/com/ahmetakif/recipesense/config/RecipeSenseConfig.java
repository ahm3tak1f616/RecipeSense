package com.ahmetakif.recipesense.config;

import com.ahmetakif.recipesense.api.TeachingMode;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class RecipeSenseConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final General GENERAL = new General(BUILDER);
    public static final Balance BALANCE = new Balance(BUILDER);
    public static final Crafters CRAFTERS = new Crafters(BUILDER);
    public static final Filters FILTERS = new Filters(BUILDER);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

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
                .protectManualRecipes(BALANCE.protectManualRecipes.get())
                .maxRecipesPerScan(BALANCE.maxRecipesPerScan.get())
                .respectBuildingLevel(BALANCE.respectBuildingLevel.get())
                .respectResearch(BALANCE.respectResearch.get())
                .autoPruneUnused(BALANCE.autoPruneUnused.get())
                .teachCrafting(CRAFTERS.teachCrafting.get())
                .teachSmelting(CRAFTERS.teachSmelting.get())
                .proactiveStaples(CRAFTERS.proactiveStaples.get())
                .blacklistedHuts(List.copyOf(CRAFTERS.blacklistedHuts.get()))
                .allowModdedRecipes(FILTERS.allowModdedRecipes.get())
                .itemWhitelist(List.copyOf(FILTERS.itemWhitelist.get()))
                .itemBlacklist(List.copyOf(FILTERS.itemBlacklist.get()))
                .modBlacklist(List.copyOf(FILTERS.modBlacklist.get()))
                .tagBlacklist(List.copyOf(FILTERS.tagBlacklist.get()))
                .build();
    }

    private static boolean isNonBlankString(Object value) {
        return value instanceof String text && !text.isBlank();
    }

    public static final class General {
        public final ForgeConfigSpec.BooleanValue enabled;
        public final ForgeConfigSpec.EnumValue<TeachingMode> teachingMode;
        public final ForgeConfigSpec.IntValue scanIntervalSeconds;
        public final ForgeConfigSpec.BooleanValue notifyPlayers;
        public final ForgeConfigSpec.BooleanValue debugLogging;

        private General(ForgeConfigSpec.Builder builder) {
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
        public final ForgeConfigSpec.IntValue reservedFreeSlots;
        public final ForgeConfigSpec.BooleanValue protectManualRecipes;
        public final ForgeConfigSpec.IntValue maxRecipesPerScan;
        public final ForgeConfigSpec.BooleanValue respectBuildingLevel;
        public final ForgeConfigSpec.BooleanValue respectResearch;
        public final ForgeConfigSpec.BooleanValue autoPruneUnused;

        private Balance(ForgeConfigSpec.Builder builder) {
            builder.comment("Slot budget, rate-limiting, and progression rules").push("balance");

            reservedFreeSlots = builder
                    .comment("Minimum number of recipe slots kept free for manual player recipes.")
                    .defineInRange(
                            "reserved_free_slots",
                            RecipeSenseConfigData.DEFAULT_RESERVED_FREE_SLOTS,
                            0,
                            RecipeSenseConfigData.MAX_RESERVED_FREE_SLOTS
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
        public final ForgeConfigSpec.BooleanValue teachCrafting;
        public final ForgeConfigSpec.BooleanValue teachSmelting;
        public final ForgeConfigSpec.BooleanValue proactiveStaples;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> blacklistedHuts;

        private Crafters(ForgeConfigSpec.Builder builder) {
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

            blacklistedHuts = builder
                    .comment("MineColonies building IDs excluded from automatic teaching (e.g., [\"minecolonies:blacksmith\"]).")
                    .defineListAllowEmpty("blacklisted_huts", List.of(), RecipeSenseConfig::isNonBlankString);

            builder.pop();
        }
    }

    public static final class Filters {
        public final ForgeConfigSpec.BooleanValue allowModdedRecipes;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> itemWhitelist;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> itemBlacklist;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> modBlacklist;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> tagBlacklist;

        private Filters(ForgeConfigSpec.Builder builder) {
            builder.comment("Item, mod, and tag filters").push("filters");

            allowModdedRecipes = builder
                    .comment("Allow teaching recipes from mods other than Minecraft and MineColonies.")
                    .define("allow_modded_recipes", RecipeSenseConfigData.DEFAULT_ALLOW_MODDED_RECIPES);

            itemWhitelist = builder
                    .comment("If non-empty, only output item IDs in this list can be taught.")
                    .defineListAllowEmpty("item_whitelist", List.of(), RecipeSenseConfig::isNonBlankString);

            itemBlacklist = builder
                    .comment("Output item IDs never taught by RecipeSense.")
                    .defineListAllowEmpty("item_blacklist", List.of(), RecipeSenseConfig::isNonBlankString);

            modBlacklist = builder
                    .comment("Mod namespaces excluded from teaching (e.g., [\"create\"]).")
                    .defineListAllowEmpty("mod_blacklist", List.of(), RecipeSenseConfig::isNonBlankString);

            tagBlacklist = builder
                    .comment("Output item tags excluded from teaching (e.g., [\"#forge:ingots/brass\"]).")
                    .defineListAllowEmpty("tag_blacklist", List.of(), RecipeSenseConfig::isNonBlankString);

            builder.pop();
        }
    }
}
