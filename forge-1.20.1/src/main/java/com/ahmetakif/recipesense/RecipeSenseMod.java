package com.ahmetakif.recipesense;

import com.ahmetakif.recipesense.client.RecipeSenseClient;
import com.ahmetakif.recipesense.command.RecipeSenseCommands;
import com.ahmetakif.recipesense.config.RecipeSenseConfig;
import com.ahmetakif.recipesense.service.RecipeSenseService;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(RecipeSenseMod.MOD_ID)
public class RecipeSenseMod {
    public static final String MOD_ID = "recipesense";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final RecipeSenseService SERVICE = new RecipeSenseService();

    public RecipeSenseMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, RecipeSenseConfig.SPEC);

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(RecipeSenseMod::onConfigLoading);
        modEventBus.addListener(RecipeSenseMod::onConfigReloading);

        MinecraftForge.EVENT_BUS.addListener(RecipeSenseMod::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(RecipeSenseMod::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(RecipeSenseMod::onAddReloadListeners);
        RecipeSenseCommands.register(MinecraftForge.EVENT_BUS);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RecipeSenseClient.init());

        LOGGER.debug("RecipeSense Forge initialized.");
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

    private static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SERVICE.onServerTick(event.getServer());
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SERVICE.onServerStopped();
    }
}
