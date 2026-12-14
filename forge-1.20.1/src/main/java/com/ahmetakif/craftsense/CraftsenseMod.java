package com.ahmetakif.craftsense;

import com.ahmetakif.craftsense.client.CraftsenseClient;
import com.ahmetakif.craftsense.command.CraftsenseCommands;
import com.ahmetakif.craftsense.config.CraftsenseConfig;
import com.ahmetakif.craftsense.service.CraftsenseService;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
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

@Mod(CraftsenseMod.MOD_ID)
public class CraftsenseMod {
    public static final String MOD_ID = "craftsense";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final CraftsenseService SERVICE = new CraftsenseService();

    public CraftsenseMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CraftsenseConfig.SPEC);

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(CraftsenseMod::onConfigLoading);
        modEventBus.addListener(CraftsenseMod::onConfigReloading);

        MinecraftForge.EVENT_BUS.addListener(CraftsenseMod::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(CraftsenseMod::onServerStopped);
        CraftsenseCommands.register(MinecraftForge.EVENT_BUS);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CraftsenseClient.init());

        LOGGER.debug("Craftsense Forge initialized.");
    }

    public static CraftsenseService getService() {
        return SERVICE;
    }

    private static void onConfigLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == CraftsenseConfig.SPEC) {
            SERVICE.onConfigChanged();
        }
    }

    private static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == CraftsenseConfig.SPEC) {
            SERVICE.onConfigChanged();
        }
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
