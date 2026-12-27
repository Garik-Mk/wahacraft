package com.wahacraft;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import com.wahacraft.registry.ModBlocks;
import com.wahacraft.registry.ModItems;
import com.wahacraft.registry.ModCreativeTabs;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

import com.wahacraft.astartes.AstartesRegistry;

import com.wahacraft.npc.NpcRegistry;
import com.wahacraft.worldgen.MarsStructureTypes;
import com.wahacraft.trade.TradeRegistry;

@Mod(Wahacraft.MODID)
public class Wahacraft {

    public static final String MODID = "wahacraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Wahacraft(IEventBus modEventBus) {

        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        TradeRegistry.register(modEventBus);
        AstartesRegistry.register(modEventBus);
        NpcRegistry.register(modEventBus);
        MarsStructureTypes.register(modEventBus);

        LOGGER.info("Wahacraft initialized");
    }
}