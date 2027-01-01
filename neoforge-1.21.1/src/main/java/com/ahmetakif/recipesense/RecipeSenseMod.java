package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.command.RecipeSenseCommands;
import com.ahmetakif.recipesense.config.RecipeSenseConfig;
import com.ahmetakif.recipesense.service.RecipeSenseService;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod(RecipeSenseMod.MOD_ID)
public class RecipeSenseMod {
    public static final String MOD_ID = "recipesense";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final RecipeSenseService SERVICE = new RecipeSenseService();

    public RecipeSenseMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, RecipeSenseConfig.SPEC);

        modEventBus.addListener(RecipeSenseMod::onConfigLoading);
        modEventBus.addListener(RecipeSenseMod::onConfigReloading);
        NeoForge.EVENT_BUS.addListener(RecipeSenseMod::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(RecipeSenseMod::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RecipeSenseMod::onAddReloadListeners);
        RecipeSenseCommands.register(NeoForge.EVENT_BUS);

        LOGGER.debug("RecipeSense NeoForge initialized.");
    }

    public static RecipeSenseService getService() {
        return SERVICE;
    }

    private static void onConfigLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == RecipeSenseConfig.SPEC) {
            SERVICE.onConfigLoaded(event.getConfig());
        }
    }

    private static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == RecipeSenseConfig.SPEC) {
            SERVICE.onConfigLoaded(event.getConfig());
        }
    }

    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        SERVICE.onDatapackReload();
    }

    private static void onServerTickPost(ServerTickEvent.Post event) {
        SERVICE.onServerTick(event.getServer());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SERVICE.onServerStopped();
    }
}
