package com.ahmetakif.recipesense.client;

import com.ahmetakif.recipesense.client.gui.RecipeSenseConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

public final class RecipeSenseClient {
    private RecipeSenseClient() {
    }

    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new RecipeSenseConfigScreen(parent)
                )
        );
    }
}
