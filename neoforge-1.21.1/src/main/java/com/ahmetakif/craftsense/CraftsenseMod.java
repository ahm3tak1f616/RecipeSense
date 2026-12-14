package com.ahmetakif.craftsense;

import com.ahmetakif.craftsense.command.CraftsenseCommands;
import com.ahmetakif.craftsense.config.CraftsenseConfig;
import com.ahmetakif.craftsense.service.CraftsenseService;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod(CraftsenseMod.MOD_ID)
public class CraftsenseMod {
    public static final String MOD_ID = "craftsense";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final CraftsenseService SERVICE = new CraftsenseService();

    public CraftsenseMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, CraftsenseConfig.SPEC);

        modEventBus.addListener(CraftsenseMod::onConfigLoading);
        modEventBus.addListener(CraftsenseMod::onConfigReloading);
        NeoForge.EVENT_BUS.addListener(CraftsenseMod::onServerTickPost);
        NeoForge.EVENT_BUS.addListener(CraftsenseMod::onServerStopped);
        CraftsenseCommands.register(NeoForge.EVENT_BUS);

        LOGGER.debug("Craftsense NeoForge initialized.");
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

    private static void onServerTickPost(ServerTickEvent.Post event) {
        SERVICE.onServerTick(event.getServer());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        SERVICE.onServerStopped();
    }
}
