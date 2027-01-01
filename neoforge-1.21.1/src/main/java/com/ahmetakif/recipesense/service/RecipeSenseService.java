package com.ahmetakif.recipesense.service;

import com.ahmetakif.recipesense.RecipeSenseMod;
import com.ahmetakif.recipesense.api.TeachingMode;
import com.ahmetakif.recipesense.bridge.MinecoloniesColonyBridge;
import com.ahmetakif.recipesense.bridge.MinecoloniesRecipeIndex;
import com.ahmetakif.recipesense.command.ClearReport;
import com.ahmetakif.recipesense.command.InspectReport;
import com.ahmetakif.recipesense.command.PreviewReport;
import com.ahmetakif.recipesense.command.StatusSnapshot;
import com.ahmetakif.recipesense.command.SyncReport;
import com.ahmetakif.recipesense.config.RecipeSenseConfig;
import com.ahmetakif.recipesense.config.RecipeSenseConfigData;
import com.ahmetakif.recipesense.engine.RecipeSenseEngine;
import com.ahmetakif.recipesense.state.TaughtRecipeTracker;
import com.ahmetakif.recipesense.storage.RecipeSenseSavedData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.fml.config.ModConfig;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class RecipeSenseService {
    private final MinecoloniesRecipeIndex recipeIndex = new MinecoloniesRecipeIndex();

    private volatile RecipeSenseConfigData configSnapshot = RecipeSenseConfigData.defaults();
    private volatile ModConfig loadedConfig;
    private MinecraftServer activeServer;
    private RecipeSenseSavedData savedData;
    private RecipeSenseEngine engine;
    private long tickCounter;

    public RecipeSenseConfigData getConfig() {
        return configSnapshot;
    }

    public void onConfigLoaded(ModConfig config) {
        this.loadedConfig = config;
        configSnapshot = RecipeSenseConfig.bake();
    }

    public void onConfigChanged() {
        configSnapshot = RecipeSenseConfig.bake();
    }

    public void onDatapackReload() {
        recipeIndex.invalidate();
    }

    public RecipeSenseConfigData reloadConfig() {
        recipeIndex.invalidate();
        ModConfig modConfig = this.loadedConfig;
        if (modConfig != null && modConfig.getLoadedConfig() != null) {
            try {
                if (modConfig.getLoadedConfig().config() instanceof com.electronwill.nightconfig.core.file.FileConfig fileConfig) {
                    fileConfig.load();
                }
            } catch (RuntimeException ex) {
                RecipeSenseMod.LOGGER.warn("Failed to reload RecipeSense config from disk; keeping previous values.", ex);
            }
        }
        configSnapshot = RecipeSenseConfig.bake();
        return configSnapshot;
    }

    public boolean toggleColonyPaused(MinecraftServer server, IColony colony) {
        ensureServerBound(server);
        boolean paused = savedData.tracker().toggleColonyPaused(
                colony.getDimension().location().toString(),
                colony.getID()
        );
        savedData.syncDirtyState();
        return paused;
    }

    public boolean toggleGlobalEnabled() {
        boolean next = !configSnapshot.isEnabled();
        if (RecipeSenseConfig.SPEC.isLoaded()) {
            RecipeSenseConfig.GENERAL.enabled.set(next);
            RecipeSenseConfig.GENERAL.enabled.save();
        }
        configSnapshot = RecipeSenseConfig.bake();
        return next;
    }

    public void onServerStopped() {
        activeServer = null;
        savedData = null;
        engine = null;
        tickCounter = 0L;
        recipeIndex.invalidate();
    }

    public void onServerTick(MinecraftServer server) {
        if (server == null || !server.isRunning()) {
            return;
        }
        if (server.tickRateManager().isFrozen() && !server.tickRateManager().isSteppingForward()) {
            return;
        }
        ensureServerBound(server);

        tickCounter++;
        RecipeSenseConfigData config = configSnapshot;
        int intervalTicks = config.getScanIntervalTicks();
        if (tickCounter % intervalTicks == 0L) {
            pruneDeletedColonies(server);
        }

        if (!config.isEnabled() || config.getTeachingMode() == TeachingMode.MANUAL_ONLY) {
            return;
        }

        IColonyManager colonyManager = IColonyManager.getInstance();
        if (colonyManager == null) {
            return;
        }
        List<IColony> colonies = colonyManager.getAllColonies();
        if (colonies == null || colonies.isEmpty()) {
            return;
        }

        for (IColony colony : colonies) {
            if (colony == null || colony.isRemote() || !colony.isActive()) {
                continue;
            }
            if (!(colony.getWorld() instanceof ServerLevel level) || colony.getLoadedChunkCount() <= 0) {
                continue;
            }
            int stagger = Math.floorMod(colony.getID() * 31 + colony.getDimension().location().hashCode(), intervalTicks);
            if ((tickCounter + stagger) % intervalTicks != 0L) {
                continue;
            }

            try {
                SyncReport report = engine.scanColony(new MinecoloniesColonyBridge(level, colony, recipeIndex), false);
                savedData.syncDirtyState();
                if (config.isDebugLogging() && (report.totalTaught() > 0 || report.totalSkipped() > 0)) {
                    RecipeSenseMod.LOGGER.info(
                            "Scan colony {} ({}): taught={}, skipped={}",
                            colony.getID(),
                            report.colonyName(),
                            report.totalTaught(),
                            report.totalSkipped()
                    );
                }
                if (config.isNotifyPlayers() && report.totalTaught() > 0) {
                    notifyColonyMembers(colony, report);
                }
            } catch (RuntimeException ex) {
                RecipeSenseMod.LOGGER.error("RecipeSense scan failed for colony {}", colony.getID(), ex);
            }
        }
    }

    public StatusSnapshot getStatus(MinecraftServer server, IColony colony) {
        ensureServerBound(server);
        return engine.getStatus(bridgeFor(server, colony));
    }

    public SyncReport syncColony(MinecraftServer server, IColony colony, String hutFilter) {
        ensureServerBound(server);
        SyncReport report = engine.syncColony(bridgeFor(server, colony), hutFilter);
        savedData.syncDirtyState();
        if (configSnapshot.isDebugLogging()) {
            RecipeSenseMod.LOGGER.info(
                    "Sync colony {} ({}): taught={}, skipped={}",
                    colony.getID(),
                    report.colonyName(),
                    report.totalTaught(),
                    report.totalSkipped()
            );
        }
        return report;
    }

    public PreviewReport previewColony(MinecraftServer server, IColony colony, String hutFilter) {
        ensureServerBound(server);
        return engine.previewColony(bridgeFor(server, colony), hutFilter);
    }

    public InspectReport inspectItem(MinecraftServer server, IColony colony, String itemId) {
        ensureServerBound(server);
        return engine.inspectItem(bridgeFor(server, colony), itemId);
    }

    public SyncReport simulateDemand(
            MinecraftServer server,
            IColony colony,
            List<Set<String>> demandGroups,
            String hutFilter
    ) {
        ensureServerBound(server);
        SyncReport report = engine.simulateDemand(bridgeFor(server, colony), demandGroups, hutFilter);
        savedData.syncDirtyState();
        if (configSnapshot.isNotifyPlayers() && report.totalTaught() > 0) {
            notifyColonyMembers(colony, report);
        }
        return report;
    }

    public ClearReport clearAuto(MinecraftServer server, IColony colony, String hutFilter) {
        ensureServerBound(server);
        ClearReport report = engine.clearAutoRecipes(bridgeFor(server, colony), hutFilter);
        savedData.syncDirtyState();
        if (configSnapshot.isDebugLogging()) {
            RecipeSenseMod.LOGGER.info(
                    "Clear-auto colony {} ({}): removed={}, preserved={}",
                    colony.getID(),
                    report.colonyName(),
                    report.removedRecipes(),
                    report.preservedManualRecipes()
            );
        }
        return report;
    }

    private void pruneDeletedColonies(MinecraftServer server) {
        Set<TaughtRecipeTracker.ColonyKey> tracked = savedData.tracker().getTrackedColonies();
        if (tracked.isEmpty()) {
            return;
        }
        IColonyManager manager = IColonyManager.getInstance();
        if (manager == null) {
            return;
        }
        Map<String, ServerLevel> loadedLevels = new HashMap<>();
        for (ServerLevel level : server.getAllLevels()) {
            loadedLevels.put(level.dimension().location().toString(), level);
        }
        for (TaughtRecipeTracker.ColonyKey ref : tracked) {
            ServerLevel level = loadedLevels.get(ref.dimensionId());
            if (level != null && manager.getColonyByWorld(ref.colonyId(), level) == null) {
                savedData.tracker().clearColony(ref.dimensionId(), ref.colonyId());
            }
        }
        savedData.syncDirtyState();
    }

    private void ensureServerBound(MinecraftServer server) {
        Objects.requireNonNull(server, "server must not be null");
        if (activeServer != server || savedData == null || engine == null) {
            activeServer = server;
            savedData = RecipeSenseSavedData.get(server);
            engine = new RecipeSenseEngine(this::getConfig, savedData.tracker());
        }
    }

    private MinecoloniesColonyBridge bridgeFor(MinecraftServer server, IColony colony) {
        Objects.requireNonNull(colony, "colony must not be null");
        ServerLevel level = colony.getWorld() instanceof ServerLevel serverLevel
                ? serverLevel
                : server.getLevel(colony.getDimension());
        if (level == null) {
            level = server.overworld();
        }
        return new MinecoloniesColonyBridge(level, colony, recipeIndex);
    }

    private static void notifyColonyMembers(IColony colony, SyncReport report) {
        Collection<Player> recipients = colony.getMessagePlayerEntities();
        if (recipients == null || recipients.isEmpty()) {
            return;
        }
        SyncReport.TaughtEntry first = report.taught().get(0);
        String colonyName = report.colonyName();
        Component itemLabel = formatItemName(first.outputItemId());
        Component hutLabel = formatHutName(first.hutDisplayName());
        Component message = report.totalTaught() == 1
                ? Component.translatable("recipesense.notify.taught.single", itemLabel, hutLabel, colonyName)
                : Component.translatable("recipesense.notify.taught.multiple", report.totalTaught(), colonyName, itemLabel, hutLabel);

        for (Player player : recipients) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(message);
            }
        }
    }

    private static Component formatItemName(String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            Item item = BuiltInRegistries.ITEM.get(id);
            return item.getDescription();
        }
        return Component.literal(itemId);
    }

    private static Component formatHutName(String displayName) {
        if (displayName != null && (displayName.startsWith("com.minecolonies.")
                || displayName.startsWith("block.")
                || displayName.startsWith("building."))) {
            return Component.translatable(displayName);
        }
        return Component.literal(displayName == null ? "" : displayName);
    }
}
