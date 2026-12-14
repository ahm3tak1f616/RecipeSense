package com.ahmetakif.recipesense.client;

import com.ahmetakif.recipesense.RecipeSenseMod;
import com.ahmetakif.recipesense.client.gui.RecipeSenseConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = RecipeSenseMod.MOD_ID, dist = Dist.CLIENT)
public final class RecipeSenseClient {
    public RecipeSenseClient(ModContainer modContainer) {
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new RecipeSenseConfigScreen(parent)
        );
    }
}
