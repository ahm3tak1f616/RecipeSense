package com.ahmetakif.recipesense.api;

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

    boolean isProtectManualRecipes();

    int getMaxRecipesPerScan();

    boolean isRespectBuildingLevel();

    boolean isRespectResearch();

    boolean isAutoPruneUnused();

    boolean isTeachCrafting();

    boolean isTeachSmelting();

    boolean isProactiveStaples();

    Set<String> getBlacklistedHuts();

    boolean isAllowModdedRecipes();

    Set<String> getItemWhitelist();

    Set<String> getItemBlacklist();

    Set<String> getModBlacklist();

    Set<String> getTagBlacklist();
}
