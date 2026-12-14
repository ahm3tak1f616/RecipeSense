package com.ahmetakif.craftsense.service;

import com.ahmetakif.craftsense.CraftsenseMod;
import com.ahmetakif.craftsense.api.TeachingMode;
import com.ahmetakif.craftsense.bridge.MinecoloniesColonyBridge;
import com.ahmetakif.craftsense.bridge.MinecoloniesRecipeIndex;
import com.ahmetakif.craftsense.command.ClearReport;
import com.ahmetakif.craftsense.command.PreviewReport;
import com.ahmetakif.craftsense.command.StatusSnapshot;
import com.ahmetakif.craftsense.command.SyncReport;
import com.ahmetakif.craftsense.config.CraftsenseConfig;
import com.ahmetakif.craftsense.config.CraftsenseConfigData;
import com.ahmetakif.craftsense.engine.CraftsenseEngine;
import com.ahmetakif.craftsense.state.TaughtRecipeTracker;
import com.ahmetakif.craftsense.storage.CraftsenseSavedData;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class CraftsenseService {
    private final MinecoloniesRecipeIndex recipeIndex = new MinecoloniesRecipeIndex();

    private volatile CraftsenseConfigData configSnapshot = CraftsenseConfigData.defaults();
    private MinecraftServer activeServer;
    private CraftsenseSavedData savedData;
    private CraftsenseEngine engine;
    private long tickCounter;

    public CraftsenseConfigData getConfig() {
        return configSnapshot;
    }

    public void onConfigChanged() {
        configSnapshot = CraftsenseConfig.bake();
    }

    public CraftsenseConfigData reloadConfig() {
        recipeIndex.invalidate();
        configSnapshot = CraftsenseConfig.bake();
        return configSnapshot;
    }

    public boolean toggleEnabled() {
        boolean next = !configSnapshot.isEnabled();
        CraftsenseConfig.GENERAL.enabled.set(next);
        CraftsenseConfig.GENERAL.enabled.save();
        configSnapshot = CraftsenseConfig.bake();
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
        CraftsenseConfigData config = configSnapshot;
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
                    CraftsenseMod.LOGGER.info(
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
                CraftsenseMod.LOGGER.error("Craftsense scan failed for colony {}", colony.getID(), ex);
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
            CraftsenseMod.LOGGER.info(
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

    public ClearReport clearAuto(MinecraftServer server, IColony colony, String hutFilter) {
        ensureServerBound(server);
        ClearReport report = engine.clearAutoRecipes(bridgeFor(server, colony), hutFilter);
        savedData.syncDirtyState();
        if (configSnapshot.isDebugLogging()) {
            CraftsenseMod.LOGGER.info(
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
            savedData = CraftsenseSavedData.get(server);
            engine = new CraftsenseEngine(this::getConfig, savedData.tracker());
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
        Component message = report.totalTaught() == 1
                ? Component.translatable("craftsense.notify.taught.single", first.outputItemId(), first.hutDisplayName(), colonyName)
                : Component.translatable("craftsense.notify.taught.multiple", report.totalTaught(), colonyName, first.outputItemId(), first.hutDisplayName());

        for (Player player : recipients) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(message);
            }
        }
    }
}
