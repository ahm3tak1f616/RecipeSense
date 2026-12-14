package com.ahmetakif.craftsense.client;

import com.ahmetakif.craftsense.CraftsenseMod;
import com.ahmetakif.craftsense.client.gui.CraftsenseConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = CraftsenseMod.MOD_ID, dist = Dist.CLIENT)
public final class CraftsenseClient {
    public CraftsenseClient(ModContainer modContainer) {
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new CraftsenseConfigScreen(parent)
        );
    }
}
