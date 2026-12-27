package com.wahacraft.registry;

import com.wahacraft.Wahacraft;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Wahacraft.MODID);

    public static final DeferredItem<BlockItem> MARTIAN_REGOLITH =
            ITEMS.registerSimpleBlockItem(
                    "martian_regolith",
                    ModBlocks.MARTIAN_REGOLITH
            );

    public static final DeferredItem<BlockItem> MARTIAN_DUST =
            ITEMS.registerSimpleBlockItem(
                    "martian_dust",
                    ModBlocks.MARTIAN_DUST
            );

    public static final DeferredItem<BlockItem> MARTIAN_STONE =
            ITEMS.registerSimpleBlockItem(
                    "martian_stone",
                    ModBlocks.MARTIAN_STONE
            );

    public static final DeferredItem<BlockItem> MARTIAN_DEEPSTONE =
            ITEMS.registerSimpleBlockItem(
                    "martian_deepstone",
                    ModBlocks.MARTIAN_DEEPSTONE
            );

    public static final DeferredItem<BlockItem> MARTIAN_BASALT =
            ITEMS.registerSimpleBlockItem(
                    "martian_basalt",
                    ModBlocks.MARTIAN_BASALT
            );

    public static final DeferredItem<BlockItem> OXIDIZED_IRONSTONE =
            ITEMS.registerSimpleBlockItem(
                    "oxidized_ironstone",
                    ModBlocks.OXIDIZED_IRONSTONE
            );

    public static final DeferredItem<BlockItem> MARTIAN_SAND =
            ITEMS.registerSimpleBlockItem(
                    "martian_sand",
                    ModBlocks.MARTIAN_SAND
            );

    public static final DeferredItem<BlockItem> SOLIDIFIED_LAVA =
            ITEMS.registerSimpleBlockItem(
                    "solidified_lava",
                    ModBlocks.SOLIDIFIED_LAVA
            );

    public static final DeferredItem<BlockItem> TRADE_TERMINAL =
            ITEMS.registerSimpleBlockItem("trade_terminal", ModBlocks.TRADE_TERMINAL);

    public static final DeferredItem<Item> IMPERIAL_CREDIT =
            ITEMS.register("imperial_credit", () -> new Item(new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    private ModItems() {}
}