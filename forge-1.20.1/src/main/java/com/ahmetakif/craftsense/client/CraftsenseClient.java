package com.ahmetakif.craftsense.client;

import com.ahmetakif.craftsense.client.gui.CraftsenseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

public final class CraftsenseClient {
    private CraftsenseClient() {
    }

    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new CraftsenseConfigScreen(parent)
                )
        );
    }
}
