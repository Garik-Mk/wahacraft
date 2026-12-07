package com.wahacraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = Wahacraft.MODID, dist = Dist.CLIENT)
public class WahacraftClient {

    public WahacraftClient() {
        Wahacraft.LOGGER.info("Wahacraft client initialized");
    }
}