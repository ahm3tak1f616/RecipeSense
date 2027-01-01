package com.ahmetakif.recipesense.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ConfigBridge {
    boolean isEnabled();

    TeachingMode getTeachingMode();

    int getScanIntervalSeconds();

    default int getScanIntervalTicks() {
        return getScanIntervalSeconds() * 20;
    }

    boolean isNotifyPlayers();

    boolean isDebugLogging();

    int getReservedFreeSlots();

    default int getMaxAutoRecipesPerHut() {
        return 0;
    }

    boolean isProtectManualRecipes();

    int getMaxRecipesPerScan();

    boolean isRespectBuildingLevel();

    boolean isRespectResearch();

    boolean isAutoPruneUnused();

    boolean isTeachCrafting();

    boolean isTeachSmelting();

    boolean isProactiveStaples();

    default int getMinBuildingLevel() {
        return 1;
    }

    default Set<String> getWhitelistedHuts() {
        return Set.of();
    }

    Set<String> getBlacklistedHuts();

    default Map<String, List<String>> getCustomStaples() {
        return Map.of();
    }

    boolean isAllowModdedRecipes();

    default boolean isAvoidStorageUnpacking() {
        return true;
    }

    Set<String> getItemWhitelist();

    Set<String> getItemBlacklist();

    Set<String> getModBlacklist();

    Set<String> getTagBlacklist();

    default Set<String> getRecipeIdBlacklist() {
        return Set.of();
    }
}
